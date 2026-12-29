package tn.iit.stages.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.domain.ProgressStep;

public interface ProgressStepRepository extends JpaRepository<ProgressStep, Long> {

	List<ProgressStep> findByInternshipIdOrderByPosition(Long internshipId);

}
