package tn.iit.stages.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import tn.iit.stages.TestData;
import tn.iit.stages.TestcontainersConfiguration;
import tn.iit.stages.domain.Company;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;
import tn.iit.stages.domain.Teacher;
import tn.iit.stages.dto.AdminDashboard;
import tn.iit.stages.dto.AttentionItem;
import tn.iit.stages.dto.AttentionKind;
import tn.iit.stages.dto.DeliverableDetails;
import tn.iit.stages.dto.InternshipFilter;
import tn.iit.stages.dto.InternshipSummary;
import tn.iit.stages.dto.LabelCount;
import tn.iit.stages.dto.MeetingDetails;
import tn.iit.stages.dto.ProgressStepDetails;
import tn.iit.stages.dto.StudentSummary;
import tn.iit.stages.dto.TeacherDashboard;
import tn.iit.stages.exception.ResourceNotFoundException;

/**
 * One supervised internship in progress (s1) and one planned without supervisor (s2),
 * seen on 1 April 2027.
 */
@DataJpaTest
@Import({ TestcontainersConfiguration.class, InternshipMapper.class, InternshipService.class, DashboardService.class,
		DirectoryService.class, InternshipQueriesTests.FixedClock.class })
class InternshipQueriesTests {

	private static final Instant NOW = Instant.parse("2027-04-01T08:00:00Z");

	@Autowired
	private InternshipService internships;

	@Autowired
	private DashboardService dashboards;

	@Autowired
	private DirectoryService directory;

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private JdbcTemplate jdbc;

	private Teacher teacher;

	private Teacher otherTeacher;

	private Internship supervised;

	private Internship unsupervised;

	@BeforeEach
	void saveTwoInternships() {
		teacher = entityManager.persist(TestData.teacher("t1"));
		otherTeacher = entityManager.persist(TestData.teacher("t2"));
		Company company = entityManager.persist(TestData.company());
		supervised = TestData.internship(entityManager.persist(TestData.student("s1")), company);
		supervised.assignSupervisor(teacher);
		supervised.addStep(1, "Validée", TestData.START.plusDays(10)).declareProgress(100, null);
		supervised.getSteps().getFirst().validate(NOW);
		supervised.addStep(2, "À valider", TestData.START.plusDays(20)).declareProgress(100, null);
		supervised.addStep(3, "En retard", TestData.START.plusDays(30)).declareProgress(50, null);
		supervised.addStep(4, "Dernier jour", TestData.START.plusDays(59));
		supervised.addMeeting(LocalDateTime.of(2027, 4, 1, 8, 59), null, "Passée");
		supervised.addMeeting(LocalDateTime.of(2027, 4, 1, 9, 1), null, "À venir");
		supervised.addDeliverable("Sûr", null, "https://exemple.test/rapport", NOW);
		supervised.addDeliverable("Dangereux", null, "javascript:alert(1)", NOW.minusSeconds(60));
		entityManager.persist(supervised);
		unsupervised = entityManager.persist(TestData.internship(entityManager.persist(TestData.student("s2")), company));
		entityManager.flush();
		jdbc.update("update internships set status = 'IN_PROGRESS' where id = ?", supervised.getId());
		entityManager.clear();
	}

	@Test
	void searchCombinesItsCriteria() {
		assertThat(internships.search(InternshipFilter.none())).hasSize(2);
		assertThat(search("n-S1", null, null, false)).containsExactly(supervised.getId());
		assertThat(search("exemple", InternshipStatus.PLANNED, null, false)).containsExactly(unsupervised.getId());
		assertThat(search(" ", null, teacher.getId(), false)).containsExactly(supervised.getId());
		assertThat(search(null, null, null, true)).containsExactly(unsupervised.getId());
		assertThat(search("inconnu", null, null, false)).isEmpty();
	}

	@Test
	void wildcardsAreSearchedLiterally() {
		assertThat(search("%", null, null, false)).isEmpty();
		assertThat(search("_", null, null, false)).isEmpty();
	}

	@Test
	void teacherCannotOpenAnInternshipTheyDoNotSupervise() {
		assertThat(internships.getSupervised(supervised.getId(), teacher.getId()).steps()).hasSize(4);
		assertThatExceptionOfType(ResourceNotFoundException.class)
			.isThrownBy(() -> internships.getSupervised(supervised.getId(), otherTeacher.getId()));
		assertThatExceptionOfType(ResourceNotFoundException.class)
			.isThrownBy(() -> internships.getSupervised(unsupervised.getId(), teacher.getId()));
	}

	@Test
	void onlyIncompleteStepsPastTheirDueDateAreLate() {
		assertThat(internships.get(supervised.getId()).steps()).filteredOn(ProgressStepDetails::late)
			.extracting(ProgressStepDetails::title)
			.containsExactly("En retard");
	}

	@Test
	void onlyWebLinksAreKept() {
		assertThat(internships.get(supervised.getId()).deliverables()).extracting(DeliverableDetails::url)
			.containsExactly("https://exemple.test/rapport", null);
	}

	@Test
	void studentSeesTheirCurrentInternship() {
		assertThat(internships.findForStudent(supervised.getStudent().getId()).orElseThrow().summary().id())
			.isEqualTo(supervised.getId());
		assertThat(internships.findForStudent(-1L)).isEmpty();
	}

	@Test
	void administratorSeesCountsAndBlockingPoints() {
		AdminDashboard dashboard = dashboards.forAdministrator();

		assertThat(dashboard.inProgress()).isEqualTo(1);
		assertThat(dashboard.planned()).isEqualTo(1);
		assertThat(dashboard.unsupervised()).isEqualTo(1);
		assertThat(dashboard.lateSteps()).isEqualTo(1);
		assertThat(dashboard.byStatus()).extracting(LabelCount::count).containsExactly(1L, 1L, 0L, 0L);
		assertThat(dashboard.byProgram()).containsExactly(new LabelCount("Génie logiciel", 2));
		assertThat(dashboard.attention()).extracting(AttentionItem::kind)
			.containsExactly(AttentionKind.NO_SUPERVISOR, AttentionKind.LATE_STEP);
	}

	@Test
	void teacherSeesTheirOwnWorkOnly() {
		TeacherDashboard dashboard = dashboards.forTeacher(teacher.getId());

		assertThat(dashboard.students()).isEqualTo(1);
		assertThat(dashboard.attention()).extracting(AttentionItem::detail).containsExactly("À valider", "En retard");
		assertThat(dashboard.upcomingMeetings()).extracting(MeetingDetails::agenda).containsExactly("À venir");
		assertThat(dashboards.meetingsOf(teacher.getId())).extracting(MeetingDetails::agenda)
			.containsExactly("À venir", "Passée");
		assertThat(dashboards.forTeacher(otherTeacher.getId()).attention()).isEmpty();
	}

	@Test
	void directoryShowsCurrentInternships() {
		assertThat(directory.students()).extracting(StudentSummary::internship)
			.extracting(InternshipSummary::id)
			.containsExactlyInAnyOrder(supervised.getId(), unsupervised.getId());
		assertThat(directory.teachers()).filteredOn(t -> t.id().equals(teacher.getId()))
			.singleElement()
			.satisfies(t -> assertThat(t.currentInternships()).isEqualTo(1));
		assertThat(directory.companies()).singleElement()
			.satisfies(c -> assertThat(c.totalInternships()).isEqualTo(2));
	}

	private List<Long> search(String q, InternshipStatus status, Long supervisorId, boolean unsupervised) {
		return internships.search(new InternshipFilter(q, status, supervisorId, unsupervised))
			.stream()
			.map(InternshipSummary::id)
			.toList();
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class FixedClock {

		@Bean
		Clock clock() {
			return Clock.fixed(NOW, ZoneId.of("Africa/Tunis"));
		}

	}

}
