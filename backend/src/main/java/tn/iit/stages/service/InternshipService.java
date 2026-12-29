package tn.iit.stages.service;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.dto.InternshipDetails;
import tn.iit.stages.dto.InternshipFilter;
import tn.iit.stages.dto.InternshipSummary;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.repository.InternshipRepository;
import tn.iit.stages.repository.InternshipSpecifications;

@Service
@Transactional(readOnly = true)
public class InternshipService {

	static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "startDate", "id");

	private final InternshipRepository internships;

	private final InternshipMapper mapper;

	InternshipService(InternshipRepository internships, InternshipMapper mapper) {
		this.internships = internships;
		this.mapper = mapper;
	}

	public List<InternshipSummary> search(InternshipFilter filter) {
		Specification<Internship> criteria = Specification.unrestricted();
		if (filter.q() != null && !filter.q().isBlank()) {
			criteria = criteria.and(InternshipSpecifications.matching(filter.q()));
		}
		if (filter.status() != null) {
			criteria = criteria.and(InternshipSpecifications.withStatus(filter.status()));
		}
		if (filter.supervisorId() != null) {
			criteria = criteria.and(InternshipSpecifications.supervisedBy(filter.supervisorId()));
		}
		if (filter.unsupervised()) {
			criteria = criteria.and(InternshipSpecifications.withoutSupervisor())
				.and(InternshipSpecifications.current());
		}
		return internships.findAll(criteria, NEWEST_FIRST).stream().map(mapper::toSummary).toList();
	}

	public InternshipDetails get(Long id) {
		return internships.findById(id)
			.map(mapper::toDetails)
			.orElseThrow(() -> new ResourceNotFoundException("Internship " + id));
	}

	/**
	 * A teacher only sees the internships they supervise; any other one is "not found".
	 */
	public InternshipDetails getSupervised(Long id, Long teacherId) {
		return internships.findById(id)
			.filter(internship -> internship.getSupervisor() != null
					&& internship.getSupervisor().getId().equals(teacherId))
			.map(mapper::toDetails)
			.orElseThrow(() -> new ResourceNotFoundException("Internship " + id + " of teacher " + teacherId));
	}

	/**
	 * The student's current internship, or the most recent one if none is current. Empty if
	 * the student has no internship yet.
	 */
	public Optional<InternshipDetails> findForStudent(Long studentId) {
		List<Internship> all = internships.findByStudentIdOrderByStartDateDesc(studentId);
		return all.stream()
			.filter(internship -> internship.getStatus().isCurrent())
			.findFirst()
			.or(() -> all.stream().findFirst())
			.map(mapper::toDetails);
	}

}
