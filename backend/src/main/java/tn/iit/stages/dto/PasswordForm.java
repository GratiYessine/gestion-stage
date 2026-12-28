package tn.iit.stages.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

public record PasswordForm(@NotBlank String currentPassword, @NotBlank @Size(min = 12) String newPassword,
		@NotBlank String confirmation) {

	private static final int BCRYPT_MAX_BYTES = 72;

	public static PasswordForm empty() {
		return new PasswordForm(null, null, null);
	}

	/**
	 * BCrypt reads 72 bytes at most, and an accented letter takes two.
	 */
	@AssertTrue
	public boolean isNewPasswordShortEnough() {
		return newPassword == null || newPassword.getBytes(StandardCharsets.UTF_8).length <= BCRYPT_MAX_BYTES;
	}

	@AssertTrue
	public boolean isConfirmationIdentical() {
		return newPassword == null || confirmation == null || newPassword.equals(confirmation);
	}

	/**
	 * Keeps the passwords out of the logs.
	 */
	@Override
	public String toString() {
		return "PasswordForm[hidden]";
	}

}
