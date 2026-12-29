package tn.iit.stages.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.deser.jdk.StringDeserializer;

/**
 * Read from JSON as typed: spaces are part of a password.
 */
public record PasswordForm(@NotBlank @JsonDeserialize(using = StringDeserializer.class) String currentPassword,
		@NotBlank @Size(min = 12) @JsonDeserialize(using = StringDeserializer.class) String newPassword,
		@NotBlank @JsonDeserialize(using = StringDeserializer.class) String confirmation) {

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
