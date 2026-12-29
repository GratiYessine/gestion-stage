package tn.iit.stages.service;

import static tn.iit.stages.exception.BusinessRuleException.require;

import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.AttachedFile;
import tn.iit.stages.domain.Deliverable;
import tn.iit.stages.domain.FileFormat;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;
import tn.iit.stages.domain.ProgressStep;
import tn.iit.stages.domain.StepStatus;
import tn.iit.stages.dto.DeliverableForm;
import tn.iit.stages.dto.FileDetails;
import tn.iit.stages.dto.FileUpload;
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

	/**
	 * The file of the deliverable, or null.
	 */
	@Transactional(readOnly = true)
	public FileDetails deliverableFile(Long studentId, Long deliverableId) {
		return InternshipMapper.toDetails(findDeliverable(studentId, deliverableId).getFile());
	}

	public Long submitDeliverable(Long studentId, DeliverableForm form) {
		return submitDeliverable(studentId, form, null);
	}

	/**
	 * Returns the identifier of the new record. The file can be null.
	 */
	public Long submitDeliverable(Long studentId, DeliverableForm form, FileUpload file) {
		Internship internship = findInProgress(studentId);
		FileFormat format = file == null ? null : check(file);
		Deliverable deliverable = internship.addDeliverable(form.title(), form.description(), form.url(),
				clock.instant());
		if (file != null) {
			deliverable.attachFile(file.name(), format, file.content());
		}
		internships.flush();
		return deliverable.getId();
	}

	public void updateDeliverable(Long studentId, Long deliverableId, DeliverableForm form) {
		findDeliverable(studentId, deliverableId).update(form.title(), form.description(), form.url());
	}

	/**
	 * Changes everything or nothing. The new file can be null: the current one then stays,
	 * unless it has to be removed.
	 */
	public void updateDeliverable(Long studentId, Long deliverableId, DeliverableForm form, FileUpload newFile,
			boolean removeFile) {
		if (newFile != null) {
			attachFile(studentId, deliverableId, newFile);
		}
		else if (removeFile) {
			removeFile(studentId, deliverableId);
		}
		updateDeliverable(studentId, deliverableId, form);
	}

	/**
	 * Replaces the current file, if there is one.
	 */
	public void attachFile(Long studentId, Long deliverableId, FileUpload file) {
		Deliverable deliverable = findDeliverable(studentId, deliverableId);
		deliverable.attachFile(file.name(), check(file), file.content());
	}

	public void removeFile(Long studentId, Long deliverableId) {
		findDeliverable(studentId, deliverableId).removeFile();
	}

	private static FileFormat check(FileUpload file) {
		require(file.content().length <= FileFormat.MAX_SIZE, BusinessRule.FILE_TOO_LARGE);
		require(file.name().length() <= AttachedFile.MAX_NAME_LENGTH, BusinessRule.FILE_NAME_TOO_LONG);
		return FileFormat.of(file.name(), file.content())
			.orElseThrow(() -> new BusinessRuleException(BusinessRule.FILE_NOT_RECOGNIZED));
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
