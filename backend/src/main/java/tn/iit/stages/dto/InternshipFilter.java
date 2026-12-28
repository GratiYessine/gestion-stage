package tn.iit.stages.dto;

import tn.iit.stages.domain.InternshipStatus;

/**
 * Search criteria of the internship list. An empty criterion is ignored.
 */
public record InternshipFilter(String q, InternshipStatus status, Long supervisorId, Boolean unsupervised) {

	public InternshipFilter {
		// An unchecked box is simply absent from the request
		unsupervised = Boolean.TRUE.equals(unsupervised);
	}

	public static InternshipFilter none() {
		return new InternshipFilter(null, null, null, false);
	}

	public static InternshipFilter supervisedBy(Long teacherId) {
		return new InternshipFilter(null, null, teacherId, false);
	}

	public boolean isEmpty() {
		return (q == null || q.isBlank()) && status == null && supervisorId == null && !unsupervised;
	}

}
