package tn.iit.stages.dto;

/**
 * The detail is the title of the step concerned, or null when the whole internship is.
 */
public record AttentionItem(AttentionKind kind, Long internshipId, String studentName, String companyName,
		String detail) {
}
