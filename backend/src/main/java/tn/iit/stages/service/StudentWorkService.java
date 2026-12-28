package tn.iit.stages.service;

import static tn.iit.stages.exception.BusinessRuleException.require;

import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.Deliverable;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;
import tn.iit.stages.domain.ProgressStep;
import tn.iit.stages.domain.StepStatus;
import tn.iit.stages.dto.DeliverableForm;
import tn.iit.stages.dto.ProgressForm;
import tn.iit.stages.exception.BusinessRule;
import tn.iit.stages.exception.BusinessRuleException;
import tn.iit.stages.repository.InternshipRepository;

/**
 * What a student does with their own internship, while it is in progress.
 */
@Service
@Transactional
public class StudentWorkService {

	private final InternshipRepository internships;

	private final Clock clock;

	StudentWorkService(InternshipRepository internships, Clock clock) {
		this.internships = internships;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public ProgressForm progress(Long studentId, Long stepId) {
		ProgressStep step = findStep(studentId, stepId);
		return new ProgressForm(step.getCompletionPercent(), step.getProgressComment());
	}

	@Transactional(readOnly = true)
	public String stepTitle(Long studentId, Long stepId) {
		return findStep(studentId, stepId).getTitle();
	}

	public void declareProgress(Long studentId, Long stepId, ProgressForm form) {
		ProgressStep step = findStep(studentId, stepId);
		require(step.status() != StepStatus.VALIDATED, BusinessRule.STEP_LOCKED);
		step.declareProgress(form.completionPercent(), form.comment());
	}

	@Transactional(readOnly = true)
	public DeliverableForm deliverable(Long studentId, Long deliverableId) {
		Deliverable deliverable = findDeliverable(studentId, deliverableId);
		return new DeliverableForm(deliverable.getTitle(), deliverable.getDescription(), deliverable.getUrl());
	}

	public void submitDeliverable(Long studentId, DeliverableForm form) {
		findInProgress(studentId).addDeliverable(form.title(), form.description(), form.url(), clock.instant());
	}

	public void updateDeliverable(Long studentId, Long deliverableId, DeliverableForm form) {
		findDeliverable(studentId, deliverableId).update(form.title(), form.description(), form.url());
	}

	private Internship findInProgress(Long studentId) {
		return internships.findByStudentIdOrderByStartDateDesc(studentId)
			.stream()
			.filter(internship -> internship.getStatus() == InternshipStatus.IN_PROGRESS)
			.findFirst()
			.orElseThrow(() -> new BusinessRuleException(BusinessRule.INTERNSHIP_NOT_IN_PROGRESS));
	}

	private ProgressStep findStep(Long studentId, Long id) {
		return SupervisionService.findIn(findInProgress(studentId).getSteps(), ProgressStep::getId, id, "Step ");
	}

	private Deliverable findDeliverable(Long studentId, Long id) {
		return SupervisionService.findIn(findInProgress(studentId).getDeliverables(), Deliverable::getId, id,
				"Deliverable ");
	}

}
