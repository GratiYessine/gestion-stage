package tn.iit.stages.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "teachers")
public class Teacher extends User {

	@Column(nullable = false)
	private String department;

	protected Teacher() {
	}

	public Teacher(String firstName, String lastName, String email, String passwordHash, String department) {
		super(firstName, lastName, email, passwordHash);
		this.department = department;
	}

	public void update(String firstName, String lastName, String email, String department, boolean enabled) {
		updateAccount(firstName, lastName, email, enabled);
		this.department = department;
	}

	@Override
	public Role role() {
		return Role.TEACHER;
	}

	public String getDepartment() {
		return department;
	}

}
