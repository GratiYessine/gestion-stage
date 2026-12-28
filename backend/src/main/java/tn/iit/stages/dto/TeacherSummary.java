package tn.iit.stages.dto;

public record TeacherSummary(Long id, String name, String email, String department, boolean enabled, long currentInternships) {
}
