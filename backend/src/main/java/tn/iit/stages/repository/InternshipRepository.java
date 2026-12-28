package tn.iit.stages.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;

public interface InternshipRepository extends JpaRepository<Internship, Long>, JpaSpecificationExecutor<Internship> {

	/**
	 * Loads everything a list needs, steps included, in one query.
	 */
	@Override
	@EntityGraph(attributePaths = { "student", "company", "supervisor", "steps" })
	List<Internship> findAll(Specification<Internship> specification, Sort sort);

	@EntityGraph(attributePaths = { "student", "company", "supervisor" })
	List<Internship> findBySupervisorIdOrderByStartDateDesc(Long supervisorId);

	@EntityGraph(attributePaths = { "student", "company", "supervisor" })
	List<Internship> findByStudentIdOrderByStartDateDesc(Long studentId);

	boolean existsByStudentId(Long studentId);

	boolean existsByStudentIdAndStatusIn(Long studentId, Collection<InternshipStatus> statuses);

	boolean existsByCompanyId(Long companyId);

	boolean existsBySupervisorId(Long supervisorId);

	@Query("select i.status as status, count(i) as total from Internship i group by i.status")
	List<StatusCount> countByStatus();

	interface StatusCount {

		InternshipStatus getStatus();

		long getTotal();

	}

}
