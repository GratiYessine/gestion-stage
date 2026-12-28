package tn.iit.stages.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "students")
public class Student extends User {

	@Column(nullable = false, unique = true)
	private String studentNumber;

	@Column(nullable = false)
	private String program;

	protected Student() {
	}

	public Student(String firstName, String lastName, String email, String passwordHash, String studentNumber,
			String program) {
		super(firstName, lastName, email, passwordHash);
		this.studentNumber = studentNumber;
		this.program = program;
	}

	public void update(String firstName, String lastName, String email, String studentNumber, String program,
			boolean enabled) {
		updateAccount(firstName, lastName, email, enabled);
		this.studentNumber = studentNumber;
		this.program = program;
	}

	@Override
	public Role role() {
		return Role.STUDENT;
	}

	public String getStudentNumber() {
		return studentNumber;
	}

	public String getProgram() {
		return program;
	}

}
