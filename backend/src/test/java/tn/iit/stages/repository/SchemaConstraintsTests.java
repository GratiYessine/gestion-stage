package tn.iit.stages.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import tn.iit.stages.TestData;
import tn.iit.stages.TestcontainersConfiguration;
import tn.iit.stages.domain.Internship;

/**
 * The database refuses inconsistent data even when a change bypasses the entities. Each
 * test breaks one rule with plain SQL and names the constraint that must stop it.
 */
@DataJpaTest
@Import(TestcontainersConfiguration.class)
class SchemaConstraintsTests {

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private TestEntityManager entityManager;

	private Long internshipId;

	@BeforeEach
	void saveOneInternshipWithOneStep() {
		Internship internship = TestData.internship(entityManager.persist(TestData.student("s1")),
				entityManager.persist(TestData.company()));
		internship.addStep(1, "Analyse", null);
		internshipId = entityManager.persistAndFlush(internship).getId();
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			ck_internships_dates         | update internships set end_date = start_date
			ck_internships_supervised    | update internships set status = 'IN_PROGRESS'
			ck_internships_status        | update internships set status = 'UNKNOWN'
			ck_progress_steps_percent    | update progress_steps set completion_percent = 101
			ck_progress_steps_validated  | update progress_steps set validated_at = now()
			ck_deliverables_file_complete | insert into deliverables (internship_id, title, submitted_at, file_name, file_format, file_size, content_id) select id, 'X', now(), 'a.pdf', null, null, null from internships
			ck_deliverables_file_format | insert into deliverables (internship_id, title, submitted_at, file_name, file_format, file_size, content_id) select id, 'X', now(), 'a.exe', 'EXE', 10, 1 from internships
			ck_deliverables_file_size | insert into deliverables (internship_id, title, submitted_at, file_name, file_format, file_size, content_id) select id, 'X', now(), 'a.pdf', 'PDF', 10485761, 1 from internships
			fk_deliverables_content | insert into deliverables (internship_id, title, submitted_at, file_name, file_format, file_size, content_id) select id, 'X', now(), 'a.pdf', 'PDF', 10, -1 from internships
			ck_users_email_lowercase     | update users set email = 'Majuscule@iit.test'
			fk_internships_student       | delete from students
			fk_internships_company       | delete from companies
			""")
	void inconsistentChangeIsRefused(String constraint, String sql) {
		assertRefused(constraint, sql);
	}

	@Test
	void studentHasOnlyOneCurrentInternship() {
		assertRefused("uq_internships_current_student", copyInternship());
	}

	@Test
	void finishedInternshipLeavesRoomForANewOne() {
		jdbc.update("update internships set status = 'COMPLETED' where id = ?", internshipId);
		assertThat(jdbc.update(copyInternship())).isEqualTo(1);
	}

	@Test
	void emailIsUnique() {
		entityManager.persistAndFlush(TestData.student("s2"));
		assertRefused("uq_users_email", "update users set email = 'meme@iit.test'");
	}

	@Test
	void studentNumberIsUnique() {
		entityManager.persistAndFlush(TestData.student("s2"));
		assertRefused("uq_students_student_number", "update students set student_number = 'N-1'");
	}

	private void assertRefused(String constraint, String sql) {
		assertThatExceptionOfType(DataIntegrityViolationException.class).isThrownBy(() -> jdbc.update(sql))
			.withMessageContaining(constraint);
	}

	private static String copyInternship() {
		return """
				insert into internships (student_id, company_id, title, start_date, end_date, status)
				select student_id, company_id, title, start_date, end_date, 'PLANNED' from internships
				""";
	}

}
