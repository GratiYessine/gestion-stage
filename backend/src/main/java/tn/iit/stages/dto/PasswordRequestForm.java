package tn.iit.stages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Sent from the login page by someone who forgot their password.
 */
public record PasswordRequestForm(@NotBlank @Email @Size(max = 254) String email) {

	public static PasswordRequestForm empty() {
		return new PasswordRequestForm(null);
	}

}
