package tn.iit.stages.dto;

/**
 * Shown once to the administrator, who gives it to the person.
 */
public record TemporaryPassword(String password) {

	/**
	 * Keeps the password out of the logs.
	 */
	@Override
	public String toString() {
		return "TemporaryPassword[hidden]";
	}

}
