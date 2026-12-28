package tn.iit.stages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MeetingReportForm(@NotBlank @Size(max = 5000) String summary) {
}
