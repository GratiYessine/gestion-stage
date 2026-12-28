package tn.iit.stages.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import tn.iit.stages.TestData;
import tn.iit.stages.TestcontainersConfiguration;
import tn.iit.stages.domain.Administrator;
import tn.iit.stages.domain.Student;
import tn.iit.stages.domain.Teacher;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class UserRepositoryTests {

	@Autowired
	private UserRepository users;

	@Autowired
	private StudentRepository students;

	@Autowired
	private TeacherRepository teachers;

	@Autowired
	private TestEntityManager entityManager;

	@Test
	void eachKindOfUserIsReadBackWithItsOwnData() {
		users.save(new Administrator("Ada", "Admin", "admin@iit.test", "hash"));
		users.save(TestData.teacher("t"));
		users.save(TestData.student("s"));
		entityManager.flush();
		entityManager.clear();

		assertThat(users.findByEmail("admin@iit.test")).get().isInstanceOf(Administrator.class);
		assertThat(users.findByEmail("t@enseignant.test")).get()
			.isInstanceOfSatisfying(Teacher.class, t -> assertThat(t.getDepartment()).isEqualTo("Informatique"));
		assertThat(users.findByEmail("s@etudiant.test")).get().isInstanceOfSatisfying(Student.class, s -> {
			assertThat(s.getStudentNumber()).isEqualTo("N-s");
			assertThat(s.isEnabled()).isTrue();
		});
		assertThat(students.count()).isEqualTo(1);
		assertThat(teachers.count()).isEqualTo(1);
	}

	@Test
	void existenceChecksFindOnlyKnownValues() {
		students.saveAndFlush(TestData.student("s"));

		assertThat(users.existsByEmail("s@etudiant.test")).isTrue();
		assertThat(users.existsByEmail("inconnu@etudiant.test")).isFalse();
		assertThat(students.existsByStudentNumber("N-s")).isTrue();
		assertThat(students.existsByStudentNumber("N-inconnu")).isFalse();
	}

}
