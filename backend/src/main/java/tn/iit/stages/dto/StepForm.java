package tn.iit.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record StepForm(@NotBlank @Size(max = 200) String title, LocalDate dueDate) {

	public static StepForm empty() {
		return new StepForm(null, null);
	}

}
