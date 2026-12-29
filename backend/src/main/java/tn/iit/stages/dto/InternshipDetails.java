package tn.iit.stages.dto;

import java.util.List;
import tn.iit.stages.domain.InternshipStatus;

public record InternshipDetails(InternshipSummary summary, String description, String studentEmail, String companySector,
		String companyAddress, String companyContact, String companyEmail, String companyPhone, String supervisorEmail,
		String supervisorDepartment, List<ProgressStepDetails> steps, List<MeetingDetails> meetings,
		List<ObservationDetails> observations, List<DeliverableDetails> deliverables) {

	/**
	 * A closed internship (completed or cancelled) can no longer change.
	 */
	public boolean current() {
		return summary.status().isCurrent();
	}

	public boolean inProgress() {
		return summary.status() == InternshipStatus.IN_PROGRESS;
	}

	public boolean startable() {
		return summary.status() == InternshipStatus.PLANNED && summary.supervisorName() != null;
	}

	public boolean completable() {
		return inProgress() && !steps.isEmpty() && validatedSteps() == steps.size();
	}

	public long validatedSteps() {
		return steps.stream().filter(step -> step.validatedAt() != null).count();
	}

}
