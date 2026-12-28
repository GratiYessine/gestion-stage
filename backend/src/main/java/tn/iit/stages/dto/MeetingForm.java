package tn.iit.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record MeetingForm(@NotNull LocalDateTime scheduledAt, @NotBlank @Size(max = 255) String location,
		@NotBlank @Size(max = 500) String agenda) {

	public static MeetingForm empty() {
		return new MeetingForm(null, null, null);
	}

}
