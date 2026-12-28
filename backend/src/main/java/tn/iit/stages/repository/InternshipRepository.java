package tn.iit.stages.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;

public interface InternshipRepository extends JpaRepository<Internship, Long> {

	@EntityGraph(attributePaths = { "student", "company", "supervisor" })
	List<Internship> findBySupervisorIdOrderByStartDateDesc(Long supervisorId);

	@EntityGraph(attributePaths = { "student", "company", "supervisor" })
	List<Internship> findByStudentIdOrderByStartDateDesc(Long studentId);

	@Query("select i.status as status, count(i) as total from Internship i group by i.status")
	List<StatusCount> countByStatus();

	interface StatusCount {

		InternshipStatus getStatus();

		long getTotal();

	}

}
