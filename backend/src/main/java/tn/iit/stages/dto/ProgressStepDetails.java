package tn.iit.stages.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import tn.iit.stages.domain.StepStatus;

public record ProgressStepDetails(Long id, int position, String title, LocalDate dueDate, int completionPercent, String comment,
		StepStatus status, LocalDateTime validatedAt, boolean late) {
}
