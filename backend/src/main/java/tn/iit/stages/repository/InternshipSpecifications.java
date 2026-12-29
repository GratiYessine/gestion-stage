package tn.iit.stages.repository;

import jakarta.persistence.criteria.Predicate;
import java.util.Locale;
import java.util.stream.Stream;
import org.springframework.data.jpa.domain.Specification;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;

/**
 * Reusable search criteria for internships.
 */
public final class InternshipSpecifications {

	private static final char ESCAPE = '\\';

	private InternshipSpecifications() {
	}

	/**
	 * Matches the internship title, the student's name or number, or the company's name.
	 */
	public static Specification<Internship> matching(String text) {
		String escaped = text.strip().toLowerCase(Locale.ROOT).replaceAll("([\\\\%_])", "\\\\$1");
		String pattern = "%" + escaped + "%";
		return (internship, query, cb) -> cb.or(Stream
			.of(internship.<String>get("title"), internship.get("student").<String>get("firstName"),
					internship.get("student").<String>get("lastName"),
					internship.get("student").<String>get("studentNumber"),
					internship.get("company").<String>get("name"))
			.map(column -> cb.like(cb.lower(column), pattern, ESCAPE))
			.toArray(Predicate[]::new));
	}

	public static Specification<Internship> withStatus(InternshipStatus status) {
		return (internship, query, cb) -> cb.equal(internship.get("status"), status);
	}

	public static Specification<Internship> supervisedBy(Long teacherId) {
		return (internship, query, cb) -> cb.equal(internship.get("supervisor").get("id"), teacherId);
	}

	public static Specification<Internship> current() {
		return (internship, query, cb) -> internship.get("status")
			.in(InternshipStatus.PLANNED, InternshipStatus.IN_PROGRESS);
	}

	public static Specification<Internship> withoutSupervisor() {
		return (internship, query, cb) -> cb.isNull(internship.get("supervisor"));
	}

}
