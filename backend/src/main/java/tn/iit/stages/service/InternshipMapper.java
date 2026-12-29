package tn.iit.stages.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import tn.iit.stages.domain.AttachedFile;
import tn.iit.stages.domain.Company;
import tn.iit.stages.domain.Deliverable;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;
import tn.iit.stages.domain.Meeting;
import tn.iit.stages.domain.Observation;
import tn.iit.stages.domain.ProgressStep;
import tn.iit.stages.domain.StepStatus;
import tn.iit.stages.domain.Teacher;
import tn.iit.stages.domain.User;
import tn.iit.stages.dto.AttentionItem;
import tn.iit.stages.dto.AttentionKind;
import tn.iit.stages.dto.DeliverableDetails;
import tn.iit.stages.dto.FileDetails;
import tn.iit.stages.dto.InternshipDetails;
import tn.iit.stages.dto.InternshipSummary;
import tn.iit.stages.dto.MeetingDetails;
import tn.iit.stages.dto.ObservationDetails;
import tn.iit.stages.dto.ProgressStepDetails;

/**
 * Turns entities into the DTOs shown on screen.
 */
@Component
class InternshipMapper {

	private final Clock clock;

	InternshipMapper(Clock clock) {
		this.clock = clock;
	}

	InternshipSummary toSummary(Internship internship) {
		return new InternshipSummary(internship.getId(), internship.getTitle(), fullName(internship.getStudent()),
				internship.getStudent().getStudentNumber(), internship.getStudent().getProgram(),
				internship.getCompany().getName(), fullName(internship.getSupervisor()), internship.getStartDate(),
				internship.getEndDate(), internship.getStatus(), internship.progressPercent());
	}

	InternshipDetails toDetails(Internship internship) {
		Company company = internship.getCompany();
		Teacher supervisor = internship.getSupervisor();
		return new InternshipDetails(toSummary(internship), internship.getDescription(),
				internship.getStudent().getEmail(), company.getSector(), company.getAddress(), company.getContactName(),
				company.getContactEmail(), company.getContactPhone(), supervisor == null ? null : supervisor.getEmail(),
				supervisor == null ? null : supervisor.getDepartment(),
				steps(internship.getSteps()),
				newestFirst(internship.getMeetings(), Meeting::getScheduledAt).map(this::toDetails).toList(),
				newestFirst(internship.getObservations(), Observation::getCreatedAt).map(this::toDetails).toList(),
				newestFirst(internship.getDeliverables(), Deliverable::getSubmittedAt).map(this::toDetails).toList());
	}

	MeetingDetails toDetails(Meeting meeting) {
		return new MeetingDetails(meeting.getId(), meeting.getInternship().getId(), fullName(meeting.getInternship().getStudent()),
				meeting.getScheduledAt(), meeting.getLocation(), meeting.getAgenda(), meeting.getSummary(),
				meeting.getStatus(), !meeting.getScheduledAt().isAfter(LocalDateTime.now(clock)));
	}

	/**
	 * What needs someone to act on a current internship; empty for the others.
	 */
	Stream<AttentionItem> attention(Internship internship) {
		if (!internship.getStatus().isCurrent()) {
			return Stream.empty();
		}
		Stream<AttentionItem> missingSupervisor = internship.getSupervisor() == null
				? Stream.of(attention(internship, AttentionKind.NO_SUPERVISOR, null)) : Stream.empty();
		Stream<AttentionItem> steps = internship.getSteps().stream().flatMap(step -> {
			if (step.status() == StepStatus.DONE) {
				return Stream.of(attention(internship, AttentionKind.STEP_TO_VALIDATE, step.getTitle()));
			}
			return isLate(step) ? Stream.of(attention(internship, AttentionKind.LATE_STEP, step.getTitle()))
					: Stream.empty();
		});
		return Stream.concat(missingSupervisor, steps);
	}

	static String fullName(User user) {
		return user == null ? null : user.getFirstName() + " " + user.getLastName();
	}

	private static AttentionItem attention(Internship internship, AttentionKind kind, String detail) {
		return new AttentionItem(kind, internship.getId(), fullName(internship.getStudent()),
				internship.getCompany().getName(), detail);
	}

	/**
	 * Numbers the steps from 1 without gaps, even after one was removed.
	 */
	private List<ProgressStepDetails> steps(List<ProgressStep> steps) {
		return IntStream.range(0, steps.size()).mapToObj(index -> toDetails(index + 1, steps.get(index))).toList();
	}

	private ProgressStepDetails toDetails(int number, ProgressStep step) {
		return new ProgressStepDetails(step.getId(), number, step.getTitle(), step.getDueDate(),
				step.getCompletionPercent(), step.getProgressComment(), step.status(), local(step.getValidatedAt()),
				isLate(step));
	}

	private ObservationDetails toDetails(Observation observation) {
		return new ObservationDetails(observation.getType(), fullName(observation.getAuthor()),
				observation.getContent(), local(observation.getCreatedAt()));
	}

	private DeliverableDetails toDetails(Deliverable deliverable) {
		return new DeliverableDetails(deliverable.getId(), deliverable.getTitle(), deliverable.getDescription(),
				webAddress(deliverable.getUrl()), toDetails(deliverable.getFile()),
				local(deliverable.getSubmittedAt()));
	}

	static FileDetails toDetails(AttachedFile file) {
		return file == null ? null : new FileDetails(file.name(), file.format(), file.size());
	}

	/**
	 * A step is late when its due date has passed before the work is complete, while the
	 * internship is in progress.
	 */
	private boolean isLate(ProgressStep step) {
		return step.getInternship().getStatus() == InternshipStatus.IN_PROGRESS && step.getDueDate() != null
				&& step.getDueDate().isBefore(LocalDate.now(clock)) && step.getCompletionPercent() < 100;
	}

	private LocalDateTime local(Instant instant) {
		return instant == null ? null : LocalDateTime.ofInstant(instant, clock.getZone());
	}

	/**
	 * Keeps only http and https links, so that a stored "javascript:" link is never clickable.
	 */
	private static String webAddress(String url) {
		return url != null && url.matches("(?i)https?://.+") ? url : null;
	}

	private static <T, K extends Comparable<? super K>> Stream<T> newestFirst(List<T> items,
			Function<T, K> date) {
		return items.stream().sorted(Comparator.comparing(date).reversed());
	}

}
