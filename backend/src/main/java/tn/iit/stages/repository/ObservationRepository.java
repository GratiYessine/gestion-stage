package tn.iit.stages.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.domain.Observation;

public interface ObservationRepository extends JpaRepository<Observation, Long> {

	@EntityGraph(attributePaths = "author")
	List<Observation> findByInternshipIdOrderByCreatedAtDesc(Long internshipId);

	boolean existsByAuthorId(Long authorId);

}
