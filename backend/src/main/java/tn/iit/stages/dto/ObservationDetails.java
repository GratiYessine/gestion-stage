package tn.iit.stages.dto;

import java.time.LocalDateTime;
import tn.iit.stages.domain.ObservationType;

public record ObservationDetails(ObservationType type, String authorName, String content, LocalDateTime createdAt) {
}
