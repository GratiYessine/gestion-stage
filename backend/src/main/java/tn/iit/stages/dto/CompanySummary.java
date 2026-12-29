package tn.iit.stages.dto;

public record CompanySummary(Long id, String name, String sector, String address, String contactName, String contactEmail,
		String contactPhone, long currentInternships, long totalInternships) {
}
