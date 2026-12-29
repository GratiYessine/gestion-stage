package tn.iit.stages.service;

import static tn.iit.stages.exception.BusinessRuleException.require;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;
import tn.iit.stages.domain.Meeting;
import tn.iit.stages.domain.MeetingStatus;
import tn.iit.stages.domain.ProgressStep;
import tn.iit.stages.domain.StepStatus;
import tn.iit.stages.dto.MeetingForm;
import tn.iit.stages.dto.MeetingReportForm;
import tn.iit.stages.dto.ObservationForm;
import tn.iit.stages.dto.StepForm;
import tn.iit.stages.exception.BusinessRule;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.repository.InternshipRepository;

/**
 * What a teacher does with the internships they supervise. Every method receives the
 * teacher, and an internship of someone else is "not found".
 */
@Service
@Transactional
public class SupervisionService {

	private final InternshipRepository internships;

	private final Clock clock;

	SupervisionService(InternshipRepository internships, Clock clock) {
		this.internships = internships;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public StepForm step(Long teacherId, Long internshipId, Long stepId) {
		ProgressStep step = findStep(find(teacherId, internshipId), stepId);
		return new StepForm(step.getTitle(), step.getDueDate());
	}

	/**
	 * Returns the identifier of the new record.
	 */
	public Long addStep(Long teacherId, Long internshipId, StepForm form) {
		Internship internship = findCurrent(teacherId, internshipId);
		ProgressStep step = internship.addStep(internship.nextStepPosition(), form.title(), form.dueDate());
		internships.flush();
		return step.getId();
	}

	public void updateStep(Long teacherId, Long internshipId, Long stepId, StepForm form) {
		ProgressStep step = findStep(findCurrent(teacherId, internshipId), stepId);
		require(step.status() != StepStatus.VALIDATED, BusinessRule.STEP_LOCKED);
		step.update(form.title(), form.dueDate());
	}

	public void removeStep(Long teacherId, Long internshipId, Long stepId) {
		Internship internship = findCurrent(teacherId, internshipId);
		ProgressStep step = findStep(internship, stepId);
		require(step.status() == StepStatus.TODO, BusinessRule.STEP_ALREADY_BEGUN);
		internship.removeStep(step);
	}

	public void validateStep(Long teacherId, Long internshipId, Long stepId) {
		Internship internship = findCurrent(teacherId, internshipId);
		require(internship.getStatus() == InternshipStatus.IN_PROGRESS, BusinessRule.INTERNSHIP_NOT_IN_PROGRESS);
		ProgressStep step = findStep(internship, stepId);
		require(step.status() != StepStatus.VALIDATED, BusinessRule.STEP_LOCKED);
		require(step.status() == StepStatus.DONE, BusinessRule.STEP_NOT_COMPLETE);
		step.validate(clock.instant());
	}

	@Transactional(readOnly = true)
	public MeetingForm meeting(Long teacherId, Long internshipId, Long meetingId) {
		Meeting meeting = findMeeting(find(teacherId, internshipId), meetingId);
		return new MeetingForm(meeting.getScheduledAt(), meeting.getLocation(), meeting.getAgenda());
	}

	/**
	 * Returns the identifier of the new record.
	 */
	public Long planMeeting(Long teacherId, Long internshipId, MeetingForm form) {
		Meeting meeting = findCurrent(teacherId, internshipId).addMeeting(form.scheduledAt(), form.location(),
				form.agenda());
		internships.flush();
		return meeting.getId();
	}

	public void updateMeeting(Long teacherId, Long internshipId, Long meetingId, MeetingForm form) {
		findPlannedMeeting(teacherId, internshipId, meetingId).reschedule(form.scheduledAt(), form.location(),
				form.agenda());
	}

	public void cancelMeeting(Long teacherId, Long internshipId, Long meetingId) {
		findPlannedMeeting(teacherId, internshipId, meetingId).cancel();
	}

	@Transactional(readOnly = true)
	public MeetingReportForm report(Long teacherId, Long internshipId, Long meetingId) {
		return new MeetingReportForm(findMeeting(find(teacherId, internshipId), meetingId).getSummary());
	}

	public void reportMeeting(Long teacherId, Long internshipId, Long meetingId, MeetingReportForm form) {
		Meeting meeting = findMeeting(findCurrent(teacherId, internshipId), meetingId);
		require(meeting.getStatus() != MeetingStatus.CANCELLED, BusinessRule.MEETING_CANCELLED);
		require(!meeting.getScheduledAt().isAfter(LocalDateTime.now(clock)), BusinessRule.MEETING_NOT_HELD_YET);
		meeting.report(form.summary());
	}

	public void addObservation(Long teacherId, Long internshipId, ObservationForm form) {
		Internship internship = findCurrent(teacherId, internshipId);
		internship.addObservation(internship.getSupervisor(), form.type(), form.content(), clock.instant());
	}

	private Internship find(Long teacherId, Long internshipId) {
		return internships.findById(internshipId)
			.filter(internship -> internship.getSupervisor() != null
					&& internship.getSupervisor().getId().equals(teacherId))
			.orElseThrow(() -> new ResourceNotFoundException(
					"Internship " + internshipId + " of teacher " + teacherId));
	}

	private Internship findCurrent(Long teacherId, Long internshipId) {
		Internship internship = find(teacherId, internshipId);
		require(internship.getStatus().isCurrent(), BusinessRule.INTERNSHIP_CLOSED);
		return internship;
	}

	private Meeting findPlannedMeeting(Long teacherId, Long internshipId, Long meetingId) {
		Meeting meeting = findMeeting(findCurrent(teacherId, internshipId), meetingId);
		require(meeting.getStatus() == MeetingStatus.PLANNED, BusinessRule.MEETING_CLOSED);
		return meeting;
	}

	private static ProgressStep findStep(Internship internship, Long id) {
		return findIn(internship.getSteps(), ProgressStep::getId, id, "Step ");
	}

	private static Meeting findMeeting(Internship internship, Long id) {
		return findIn(internship.getMeetings(), Meeting::getId, id, "Meeting ");
	}

	/**
	 * Looks inside the internship only, so that an identifier from another one is "not found".
	 */
	static <T> T findIn(List<T> items, Function<T, Long> identifier, Long id, String label) {
		return items.stream()
			.filter(item -> Objects.equals(identifier.apply(item), id))
			.findFirst()
			.orElseThrow(() -> new ResourceNotFoundException(label + id));
	}

}
