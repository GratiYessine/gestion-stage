package tn.iit.stages.dto;

import java.time.LocalDate;
import tn.iit.stages.domain.InternshipStatus;

public record InternshipSummary(Long id, String title, String studentName, String studentNumber, String program,
		String companyName, String supervisorName, LocalDate startDate, LocalDate endDate, InternshipStatus status,
		int progressPercent) {
}
