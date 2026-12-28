package tn.iit.stages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TeacherForm(@NotBlank @Size(max = 100) String firstName, @NotBlank @Size(max = 100) String lastName,
		@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 100) String department,
		Boolean enabled) {

	public TeacherForm {
		// An unchecked box is simply absent from the request
		enabled = Boolean.TRUE.equals(enabled);
	}

	public static TeacherForm empty() {
		return new TeacherForm(null, null, null, null, true);
	}

}
