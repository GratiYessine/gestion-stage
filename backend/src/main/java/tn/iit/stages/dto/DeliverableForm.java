package tn.iit.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Only web links are accepted, so that a "javascript:" link is never stored.
 */
public record DeliverableForm(@NotBlank @Size(max = 200) String title, @Size(max = 5000) String description,
		@Pattern(regexp = "(?i)https?://\\S+") @Size(max = 2048) String url) {

	public static DeliverableForm empty() {
		return new DeliverableForm(null, null, null);
	}

}
