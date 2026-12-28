package tn.iit.stages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudentForm(@NotBlank @Size(max = 100) String firstName, @NotBlank @Size(max = 100) String lastName,
		@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 30) String studentNumber,
		@NotBlank @Size(max = 100) String program, Boolean enabled) {

	public StudentForm {
		// An unchecked box is simply absent from the request
		enabled = Boolean.TRUE.equals(enabled);
	}

	public static StudentForm empty() {
		return new StudentForm(null, null, null, null, null, true);
	}

}
