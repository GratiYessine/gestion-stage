package tn.iit.stages.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.domain.Deliverable;

public interface DeliverableRepository extends JpaRepository<Deliverable, Long> {

	List<Deliverable> findByInternshipIdOrderBySubmittedAtDesc(Long internshipId);

	Optional<Deliverable> findByIdAndInternshipId(Long id, Long internshipId);

	Optional<Deliverable> findByIdAndInternshipIdAndInternshipSupervisorId(Long id, Long internshipId,
			Long supervisorId);

	Optional<Deliverable> findByIdAndInternshipStudentId(Long id, Long studentId);

}
