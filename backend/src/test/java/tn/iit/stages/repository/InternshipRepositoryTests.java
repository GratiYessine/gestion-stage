package tn.iit.stages.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDateTime;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import tn.iit.stages.TestData;
import tn.iit.stages.TestFiles;
import tn.iit.stages.TestcontainersConfiguration;
import tn.iit.stages.domain.AttachedFile;
import tn.iit.stages.domain.Company;
import tn.iit.stages.domain.Deliverable;
import tn.iit.stages.domain.FileFormat;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;
import tn.iit.stages.domain.Meeting;
import tn.iit.stages.domain.Observation;
import tn.iit.stages.domain.ObservationType;
import tn.iit.stages.domain.ProgressStep;
import tn.iit.stages.domain.StepStatus;
import tn.iit.stages.domain.Student;
import tn.iit.stages.domain.Teacher;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class InternshipRepositoryTests {

	private static final Instant NOW = Instant.parse("2027-03-01T09:00:00Z");

	@Autowired
	private InternshipRepository internships;

	@Autowired
	private ProgressStepRepository steps;

	@Autowired
	private MeetingRepository meetings;

	@Autowired
	private ObservationRepository observations;

	@Autowired
	private DeliverableRepository deliverables;

	@Autowired
	private TestEntityManager entityManager;

	private Company company;

	private Teacher teacher;

	private Internship internship;

	@BeforeEach
	void saveOneSupervisedInternship() {
		company = entityManager.persist(TestData.company());
		teacher = entityManager.persist(TestData.teacher("t1"));
		internship = TestData.internship(entityManager.persist(TestData.student("s1")), company);
		internship.assignSupervisor(teacher);
		internships.save(internship);
	}

	@Test
	void teacherSeesOnlyTheirInternshipsWithStudentAndCompanyLoaded() {
		Internship other = TestData.internship(entityManager.persist(TestData.student("s2")), company);
		other.assignSupervisor(entityManager.persist(TestData.teacher("t2")));
		internships.save(other);
		flushAndClear();

		assertThat(internships.findBySupervisorIdOrderByStartDateDesc(teacher.getId())).singleElement()
			.satisfies(found -> {
				assertThat(found.getId()).isEqualTo(internship.getId());
				assertThat(Hibernate.isInitialized(found.getStudent())).isTrue();
				assertThat(Hibernate.isInitialized(found.getCompany())).isTrue();
				assertThat(found.getStudent().getStudentNumber()).isEqualTo("N-s1");
			});
	}

	@Test
	void studentSeesTheirInternship() {
		Student withoutInternship = entityManager.persist(TestData.student("s2"));
		flushAndClear();

		assertThat(internships.findByStudentIdOrderByStartDateDesc(internship.getStudent().getId())).singleElement()
			.satisfies(found -> assertThat(found.getSupervisor().getId()).isEqualTo(teacher.getId()));
		assertThat(internships.findByStudentIdOrderByStartDateDesc(withoutInternship.getId())).isEmpty();
	}

	@Test
	void internshipsAreCountedByStatus() {
		internships.save(TestData.internship(entityManager.persist(TestData.student("s2")), company));
		flushAndClear();

		assertThat(internships.countByStatus()).singleElement().satisfies(count -> {
			assertThat(count.getStatus()).isEqualTo(InternshipStatus.PLANNED);
			assertThat(count.getTotal()).isEqualTo(2);
		});
	}

	@Test
	void followUpIsSavedWithTheInternshipAndReadInOrder() {
		internship.addStep(2, "Réalisation", null);
		ProgressStep first = internship.addStep(1, "Analyse", TestData.START.plusWeeks(2));
		first.declareProgress(100, "Terminé");
		first.validate(NOW);
		internship.addMeeting(LocalDateTime.of(2027, 2, 10, 10, 0), "Salle 1", "Démarrage");
		internship.addMeeting(LocalDateTime.of(2027, 3, 10, 10, 0), "Salle 1", "Point d'étape");
		internship.addObservation(teacher, ObservationType.OBSERVATION, "Bon début", NOW);
		internship.addObservation(teacher, ObservationType.RECOMMENDATION, "Ajouter des tests", NOW.plusSeconds(60));
		internship.addDeliverable("Rapport", null, "https://exemple.test/rapport", NOW);
		internship.addDeliverable("Code source", "Remis en main propre", null, NOW.plusSeconds(60));
		flushAndClear();
		Long id = internship.getId();

		assertThat(steps.findByInternshipIdOrderByPosition(id)).extracting(ProgressStep::status)
			.containsExactly(StepStatus.VALIDATED, StepStatus.TODO);
		assertThat(steps.findByInternshipIdOrderByPosition(id).getFirst().getValidatedAt()).isEqualTo(NOW);
		assertThat(meetings.findByInternshipIdOrderByScheduledAtDesc(id)).extracting(Meeting::getScheduledAt)
			.containsExactly(LocalDateTime.of(2027, 3, 10, 10, 0), LocalDateTime.of(2027, 2, 10, 10, 0));
		assertThat(observations.findByInternshipIdOrderByCreatedAtDesc(id)).extracting(Observation::getContent)
			.containsExactly("Ajouter des tests", "Bon début");
		assertThat(deliverables.findByInternshipIdOrderBySubmittedAtDesc(id)).extracting(Deliverable::getTitle)
			.containsExactly("Code source", "Rapport");
		assertThat(internships.findById(id)).get().satisfies(found -> {
			assertThat(found.getSteps()).extracting(ProgressStep::getPosition).containsExactly(1, 2);
			assertThat(found.progressPercent()).isEqualTo(50);
		});
	}

	@Test
	void observationKeepsItsAuthorWhenTheSupervisorChanges() {
		internship.addObservation(teacher, ObservationType.OBSERVATION, "Bon début", NOW);
		internship.assignSupervisor(entityManager.persist(TestData.teacher("t2")));
		flushAndClear();

		assertThat(observations.findByInternshipIdOrderByCreatedAtDesc(internship.getId())).singleElement()
			.satisfies(found -> assertThat(found.getAuthor().getId()).isEqualTo(teacher.getId()));
	}

	@Test
	void deletingAnInternshipDeletesItsFollowUpOnly() {
		internship.addStep(1, "Analyse", null);
		internship.addMeeting(LocalDateTime.of(2027, 2, 10, 10, 0), null, null);
		internship.addObservation(teacher, ObservationType.OBSERVATION, "Bon début", NOW);
		internship.addDeliverable("Rapport", null, null, NOW).attachFile("rapport.pdf", FileFormat.PDF, TestFiles.PDF);
		flushAndClear();

		internships.deleteById(internship.getId());
		flushAndClear();

		assertThat(steps.count() + meetings.count() + observations.count() + deliverables.count()).isZero();
		assertThat(storedFiles()).isZero();
		assertThat(entityManager.find(Teacher.class, teacher.getId())).isNotNull();
		assertThat(entityManager.find(Company.class, company.getId())).isNotNull();
	}

	@Test
	void contentOfAFileIsReadOnlyWhenItIsUsed() {
		internship.addDeliverable("Rapport", null, null, NOW).attachFile("rapport.pdf", FileFormat.PDF, TestFiles.PDF);
		flushAndClear();

		Deliverable saved = onlyDeliverable();

		assertThat(saved.getFile()).isEqualTo(new AttachedFile("rapport.pdf", FileFormat.PDF, TestFiles.PDF.length));
		assertThat(Hibernate.isInitialized(saved.getContent())).isFalse();
		assertThat(saved.getContent().getBytes()).isEqualTo(TestFiles.PDF);
	}

	@Test
	void replacedOrRemovedFileLeavesNothingBehind() {
		internship.addDeliverable("Rapport", null, null, NOW).attachFile("rapport.pdf", FileFormat.PDF, TestFiles.PDF);
		flushAndClear();

		onlyDeliverable().attachFile("suivi.xlsx", FileFormat.XLSX, TestFiles.XLSX);
		flushAndClear();
		assertThat(onlyDeliverable().getFile().name()).isEqualTo("suivi.xlsx");
		assertThat(onlyDeliverable().getContent().getBytes()).isEqualTo(TestFiles.XLSX);
		assertThat(storedFiles()).isEqualTo(1);

		onlyDeliverable().removeFile();
		flushAndClear();
		assertThat(onlyDeliverable().getFile()).isNull();
		assertThat(storedFiles()).isZero();
	}

	private Deliverable onlyDeliverable() {
		return deliverables.findByInternshipIdOrderBySubmittedAtDesc(internship.getId()).getFirst();
	}

	private long storedFiles() {
		return entityManager.getEntityManager()
			.createQuery("select count(f) from FileContent f", Long.class)
			.getSingleResult();
	}

	private void flushAndClear() {
		entityManager.flush();
		entityManager.clear();
	}

}
