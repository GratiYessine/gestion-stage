package tn.iit.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.iit.stages.domain.ObservationType;

public record ObservationForm(@NotNull ObservationType type, @NotBlank @Size(max = 5000) String content) {

	public static ObservationForm empty() {
		return new ObservationForm(ObservationType.OBSERVATION, null);
	}

}
