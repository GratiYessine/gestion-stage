package tn.iit.stages.dto;

import java.time.LocalDateTime;
import tn.iit.stages.domain.MeetingStatus;

public record MeetingDetails(Long id, Long internshipId, String studentName, LocalDateTime scheduledAt, String location,
		String agenda, String summary, MeetingStatus status, boolean past) {
}
