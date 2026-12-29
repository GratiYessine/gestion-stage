package tn.iit.stages.domain;

public enum InternshipStatus {

	PLANNED, IN_PROGRESS, COMPLETED, CANCELLED;

	/**
	 * A current internship can still change; a completed or cancelled one is closed.
	 */
	public boolean isCurrent() {
		return this == PLANNED || this == IN_PROGRESS;
	}

}
