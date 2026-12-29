package tn.iit.stages.domain;

public enum PasswordState {

	/** Nobody can log in with this account yet. */
	NONE,

	/** Given by the administration, to be replaced at the next login. */
	TEMPORARY,

	/** Chosen by the owner of the account. */
	CHOSEN

}
