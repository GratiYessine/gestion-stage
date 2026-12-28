package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.domain.Student;

public interface StudentRepository extends JpaRepository<Student, Long> {

	boolean existsByStudentNumber(String studentNumber);

	boolean existsByStudentNumberAndIdNot(String studentNumber, Long id);

}
