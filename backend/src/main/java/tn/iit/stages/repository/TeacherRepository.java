package tn.iit.stages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.domain.Teacher;

public interface TeacherRepository extends JpaRepository<Teacher, Long> {

}
