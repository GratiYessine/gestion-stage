package tn.iit.stages.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "administrators")
public class Administrator extends User {

	protected Administrator() {
	}

	public Administrator(String firstName, String lastName, String email, String passwordHash) {
		super(firstName, lastName, email, passwordHash);
	}

	@Override
	public Role role() {
		return Role.ADMIN;
	}

}
