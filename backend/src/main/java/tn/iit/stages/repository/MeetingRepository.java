package tn.iit.stages.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.domain.Meeting;

public interface MeetingRepository extends JpaRepository<Meeting, Long> {

	List<Meeting> findByInternshipIdOrderByScheduledAtDesc(Long internshipId);

	@EntityGraph(attributePaths = "internship.student")
	List<Meeting> findByInternshipSupervisorIdOrderByScheduledAt(Long supervisorId);

}
