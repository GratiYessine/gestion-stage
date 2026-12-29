package tn.iit.stages.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProgressForm(@NotNull @Min(0) @Max(100) Integer completionPercent, @Size(max = 5000) String comment) {
}
