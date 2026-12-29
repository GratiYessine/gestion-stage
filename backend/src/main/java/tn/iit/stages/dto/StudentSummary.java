package tn.iit.stages.dto;

/**
 * The internship is the current one, or null.
 */
public record StudentSummary(Long id, String name, String studentNumber, String email, String program, boolean enabled,
		InternshipSummary internship) {
}
