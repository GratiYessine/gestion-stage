package tn.iit.stages.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.LocalDateTime;
import java.util.Arrays;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import tn.iit.stages.TestData;
import tn.iit.stages.TestFiles;
import tn.iit.stages.domain.Company;
import tn.iit.stages.domain.FileFormat;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;
import tn.iit.stages.domain.MeetingStatus;
import tn.iit.stages.domain.ObservationType;
import tn.iit.stages.domain.StepStatus;
import tn.iit.stages.domain.Student;
import tn.iit.stages.domain.Teacher;
import tn.iit.stages.domain.User;
import tn.iit.stages.dto.CompanyForm;
import tn.iit.stages.dto.DeliverableForm;
import tn.iit.stages.dto.FileUpload;
import tn.iit.stages.dto.InternshipForm;
import tn.iit.stages.dto.MeetingForm;
import tn.iit.stages.dto.MeetingReportForm;
import tn.iit.stages.dto.ObservationForm;
import tn.iit.stages.dto.ProgressForm;
import tn.iit.stages.dto.StepForm;
import tn.iit.stages.dto.StudentForm;
import tn.iit.stages.dto.TeacherForm;
import tn.iit.stages.exception.BusinessRule;
import tn.iit.stages.exception.BusinessRuleException;
import tn.iit.stages.exception.ResourceNotFoundException;

/**
 * Every rule that can refuse an action.
 */
@ServiceRulesTest
class BusinessRulesTests {

	private static final LocalDateTime LOCAL_NOW = LocalDateTime.of(2027, 4, 1, 9, 0);

	@Autowired
	private PeopleService people;

	@Autowired
	private CompanyService companies;

	@Autowired
	private InternshipAdminService administration;

	@Autowired
	private SupervisionService supervision;

	@Autowired
	private StudentWorkService work;

	@Autowired
	private TestEntityManager entityManager;

	private Student student;

	private Teacher teacher;

	private Teacher otherTeacher;

	private Company company;

	private Long internshipId;

	@BeforeEach
	void savePlannedInternship() {
		student = entityManager.persist(TestData.student("s1"));
		teacher = entityManager.persist(TestData.teacher("t1"));
		otherTeacher = entityManager.persist(TestData.teacher("t2"));
		company = entityManager.persist(TestData.company());
		internshipId = administration.create(internshipForm(student.getId(), null));
		reload();
	}

	@Test
	void accountsKeepUniqueEmailsAndStudentNumbers() {
		refused(BusinessRule.EMAIL_TAKEN, () -> people.createStudent(studentForm("S1@Etudiant.test", "N-9")));
		refused(BusinessRule.EMAIL_TAKEN, () -> people.createTeacher(teacherForm("t1@enseignant.test", true)));
		refused(BusinessRule.STUDENT_NUMBER_TAKEN, () -> people.createStudent(studentForm("x@etudiant.test", "N-s1")));
		refused(BusinessRule.EMAIL_TAKEN,
				() -> people.updateTeacher(teacher.getId(), teacherForm("t2@enseignant.test", true)));

		// Keeping one's own email and number is allowed
		people.updateStudent(student.getId(), studentForm("s1@etudiant.test", "N-s1"));
		assertThat(people.student(student.getId()).firstName()).isEqualTo("Nouveau");
	}

	@Test
	void newAccountHasNoUsablePassword() {
		people.createStudent(studentForm("Nouveau@Etudiant.test", "N-9"));

		User created = entityManager.getEntityManager()
			.createQuery("select u from User u where u.email = 'nouveau@etudiant.test'", User.class)
			.getSingleResult();
		assertThat(created.getPasswordHash()).isEqualTo(User.NO_PASSWORD);
		assertThat(created.isEnabled()).isTrue();
	}

	@Test
	void recordsLinkedToAnInternshipAreNotDeleted() {
		administration.assignSupervisor(internshipId, teacher.getId());
		refused(BusinessRule.STUDENT_LINKED, () -> people.deleteStudent(student.getId()));
		refused(BusinessRule.TEACHER_LINKED, () -> people.deleteTeacher(teacher.getId()));
		refused(BusinessRule.COMPANY_LINKED, () -> companies.delete(company.getId()));

		people.deleteTeacher(otherTeacher.getId());
		entityManager.flush();
		assertThat(entityManager.find(Teacher.class, otherTeacher.getId())).isNull();
	}

	@Test
	void formerSupervisorWhoWroteARemarkIsNotDeleted() {
		administration.assignSupervisor(internshipId, teacher.getId());
		supervision.addObservation(teacher.getId(), internshipId, remark());
		administration.assignSupervisor(internshipId, otherTeacher.getId());

		refused(BusinessRule.TEACHER_LINKED, () -> people.deleteTeacher(teacher.getId()));
	}

	@Test
	void unlinkedCompanyIsEditedThenDeleted() {
		companies.create(new CompanyForm("Autre société", null, null, null, null, null));
		Company created = entityManager.getEntityManager()
			.createQuery("select c from Company c where c.name = 'Autre société'", Company.class)
			.getSingleResult();
		companies.update(created.getId(), new CompanyForm("Société renommée", "Santé", null, null, null, null));
		assertThat(companies.get(created.getId()).name()).isEqualTo("Société renommée");

		companies.delete(created.getId());
		entityManager.flush();
		assertThat(entityManager.find(Company.class, created.getId())).isNull();
	}

	@Test
	void studentHasOneCurrentInternship() {
		refused(BusinessRule.STUDENT_ALREADY_PLACED,
				() -> administration.create(internshipForm(student.getId(), null)));

		administration.cancel(internshipId);
		assertThat(administration.create(internshipForm(student.getId(), teacher.getId()))).isNotNull();
	}

	@Test
	void disabledAccountsAreNotChosen() {
		people.updateTeacher(teacher.getId(), teacherForm("t1@enseignant.test", false));
		refused(BusinessRule.ACCOUNT_DISABLED, () -> administration.assignSupervisor(internshipId, teacher.getId()));

		Student disabled = TestData.student("s2");
		disabled.update("A", "B", "s2@etudiant.test", "N-s2", "Réseaux", false);
		entityManager.persist(disabled);
		refused(BusinessRule.ACCOUNT_DISABLED, () -> administration.create(internshipForm(disabled.getId(), null)));
	}

	@Test
	void internshipFollowsItsLifecycle() {
		refused(BusinessRule.SUPERVISOR_REQUIRED, () -> administration.start(internshipId));
		refused(BusinessRule.INVALID_STATUS_CHANGE, () -> administration.complete(internshipId));

		administration.assignSupervisor(internshipId, teacher.getId());
		administration.start(internshipId);
		refused(BusinessRule.INVALID_STATUS_CHANGE, () -> administration.start(internshipId));

		refused(BusinessRule.STEPS_NOT_VALIDATED, () -> administration.complete(internshipId));
		Long stepId = addStep("Conception");
		refused(BusinessRule.STEPS_NOT_VALIDATED, () -> administration.complete(internshipId));
		work.declareProgress(student.getId(), stepId, new ProgressForm(100, null));
		supervision.validateStep(teacher.getId(), internshipId, stepId);
		administration.complete(internshipId);
		reload();

		assertThat(internship().getStatus()).isEqualTo(InternshipStatus.COMPLETED);
		refused(BusinessRule.INVALID_STATUS_CHANGE, () -> administration.cancel(internshipId));
		refused(BusinessRule.INTERNSHIP_CLOSED, () -> administration.assignSupervisor(internshipId, teacher.getId()));
		refused(BusinessRule.INTERNSHIP_CLOSED,
				() -> administration.update(internshipId, internshipForm(student.getId(), null)));
		refused(BusinessRule.INTERNSHIP_CLOSED,
				() -> supervision.addObservation(teacher.getId(), internshipId, remark()));
		refused(BusinessRule.INTERNSHIP_NOT_IN_PROGRESS,
				() -> work.submitDeliverable(student.getId(), deliverable()));
	}

	@Test
	void editingAnInternshipNeverChangesItsStudent() {
		Student other = entityManager.persist(TestData.student("s2"));
		administration.update(internshipId, new InternshipForm(other.getId(), company.getId(), teacher.getId(),
				"Nouveau sujet", null, TestData.START, TestData.START.plusDays(10)));
		reload();

		assertThat(internship().getTitle()).isEqualTo("Nouveau sujet");
		assertThat(internship().getStudent().getId()).isEqualTo(student.getId());
		assertThat(internship().getSupervisor()).isNull();
	}

	@Test
	void teacherActsOnlyOnInternshipsTheySupervise() {
		administration.assignSupervisor(internshipId, teacher.getId());
		Long stepId = addStep("Conception");
		Long other = otherTeacher.getId();

		notFound(() -> supervision.addStep(other, internshipId, new StepForm("X", null)));
		notFound(() -> supervision.updateStep(other, internshipId, stepId, new StepForm("X", null)));
		notFound(() -> supervision.removeStep(other, internshipId, stepId));
		notFound(() -> supervision.validateStep(other, internshipId, stepId));
		notFound(() -> supervision.planMeeting(other, internshipId, meetingAt(LOCAL_NOW)));
		notFound(() -> supervision.addObservation(other, internshipId, remark()));
		// A step of one's own internship, reached through another internship
		Student second = entityManager.persist(TestData.student("s2"));
		Long secondId = administration.create(internshipForm(second.getId(), teacher.getId()));
		notFound(() -> supervision.updateStep(teacher.getId(), secondId, stepId, new StepForm("X", null)));
	}

	@Test
	void stepIsValidatedOnceCompleteThenLocked() {
		administration.assignSupervisor(internshipId, teacher.getId());
		Long stepId = addStep("Conception");
		refused(BusinessRule.INTERNSHIP_NOT_IN_PROGRESS,
				() -> supervision.validateStep(teacher.getId(), internshipId, stepId));
		administration.start(internshipId);
		refused(BusinessRule.STEP_NOT_COMPLETE,
				() -> supervision.validateStep(teacher.getId(), internshipId, stepId));

		work.declareProgress(student.getId(), stepId, new ProgressForm(100, "Fini"));
		refused(BusinessRule.STEP_ALREADY_BEGUN, () -> supervision.removeStep(teacher.getId(), internshipId, stepId));
		supervision.validateStep(teacher.getId(), internshipId, stepId);
		reload();

		assertThat(internship().getSteps().getFirst().status()).isEqualTo(StepStatus.VALIDATED);
		assertThat(internship().getSteps().getFirst().getValidatedAt()).isEqualTo(ServiceRulesTest.NOW);
		refused(BusinessRule.STEP_LOCKED,
				() -> work.declareProgress(student.getId(), stepId, new ProgressForm(50, null)));
		refused(BusinessRule.STEP_LOCKED,
				() -> supervision.updateStep(teacher.getId(), internshipId, stepId, new StepForm("X", null)));
		refused(BusinessRule.STEP_LOCKED, () -> supervision.validateStep(teacher.getId(), internshipId, stepId));
	}

	@Test
	void removedStepLeavesRoomForANewOne() {
		administration.assignSupervisor(internshipId, teacher.getId());
		Long first = addStep("Première");
		addStep("Deuxième");
		supervision.removeStep(teacher.getId(), internshipId, first);
		reload();
		addStep("Troisième");
		reload();

		assertThat(internship().getSteps()).extracting("title").containsExactly("Deuxième", "Troisième");
	}

	@Test
	void meetingIsReportedOnlyAfterItsTime() {
		administration.assignSupervisor(internshipId, teacher.getId());
		Long future = planMeeting(LOCAL_NOW.plusMinutes(1));
		Long past = planMeeting(LOCAL_NOW);
		MeetingReportForm report = new MeetingReportForm("Tout va bien");

		refused(BusinessRule.MEETING_NOT_HELD_YET,
				() -> supervision.reportMeeting(teacher.getId(), internshipId, future, report));
		supervision.cancelMeeting(teacher.getId(), internshipId, future);
		refused(BusinessRule.MEETING_CANCELLED,
				() -> supervision.reportMeeting(teacher.getId(), internshipId, future, report));

		supervision.reportMeeting(teacher.getId(), internshipId, past, report);
		reload();
		assertThat(internship().getMeetings()).extracting("status")
			.containsExactly(MeetingStatus.HELD, MeetingStatus.CANCELLED);
		refused(BusinessRule.MEETING_CLOSED, () -> supervision.updateMeeting(teacher.getId(), internshipId, past,
				meetingAt(LOCAL_NOW.plusDays(1))));
		refused(BusinessRule.MEETING_CLOSED,
				() -> supervision.cancelMeeting(teacher.getId(), internshipId, past));
	}

	@Test
	void studentWorksOnlyOnTheirOwnInternshipInProgress() {
		administration.assignSupervisor(internshipId, teacher.getId());
		Long stepId = addStep("Conception");
		refused(BusinessRule.INTERNSHIP_NOT_IN_PROGRESS,
				() -> work.declareProgress(student.getId(), stepId, new ProgressForm(10, null)));
		administration.start(internshipId);

		Student other = entityManager.persist(TestData.student("s2"));
		Long otherInternship = administration.create(internshipForm(other.getId(), teacher.getId()));
		administration.start(otherInternship);
		notFound(() -> work.declareProgress(other.getId(), stepId, new ProgressForm(10, null)));

		work.submitDeliverable(student.getId(), deliverable());
		reload();
		Long deliverableId = internship().getDeliverables().getFirst().getId();
		assertThat(internship().getDeliverables().getFirst().getSubmittedAt()).isEqualTo(ServiceRulesTest.NOW);
		notFound(() -> work.updateDeliverable(other.getId(), deliverableId, deliverable()));
		work.updateDeliverable(student.getId(), deliverableId, new DeliverableForm("Corrigé", null, null));
		reload();
		assertThat(internship().getDeliverables().getFirst().getTitle()).isEqualTo("Corrigé");
	}

	@Test
	void onlyAReasonablePdfOrExcelFileIsKept() {
		administration.assignSupervisor(internshipId, teacher.getId());
		administration.start(internshipId);
		Long id = work.submitDeliverable(student.getId(), deliverable(), pdf("C:\\Documents\\rapport\u202E.pdf"));
		reload();
		assertThat(work.deliverableFile(student.getId(), id).name()).isEqualTo("rapport.pdf");

		refused(BusinessRule.FILE_NOT_RECOGNIZED, () -> work.submitDeliverable(student.getId(), deliverable(),
				new FileUpload("lettre.docx", TestFiles.DOCX)));
		refused(BusinessRule.FILE_NAME_TOO_LONG,
				() -> work.attachFile(student.getId(), id, pdf("x".repeat(252) + ".pdf")));
		refused(BusinessRule.FILE_TOO_LARGE, () -> work.attachFile(student.getId(), id,
				new FileUpload("rapport.pdf", Arrays.copyOf(TestFiles.PDF, FileFormat.MAX_SIZE + 1))));
		// Refused as a whole: the title does not change without its file
		refused(BusinessRule.FILE_NOT_RECOGNIZED, () -> work.updateDeliverable(student.getId(), id,
				new DeliverableForm("Autre titre", null, null), new FileUpload("a.exe", TestFiles.PDF), false));
		reload();
		assertThat(internship().getDeliverables()).singleElement()
			.satisfies(kept -> assertThat(kept.getTitle()).isEqualTo("Rapport"))
			.satisfies(kept -> assertThat(kept.getContent().getBytes()).isEqualTo(TestFiles.PDF));

		Student other = entityManager.persist(TestData.student("s2"));
		Long otherInternship = administration.create(internshipForm(other.getId(), teacher.getId()));
		administration.start(otherInternship);
		notFound(() -> work.attachFile(other.getId(), id, pdf("intrus.pdf")));
		notFound(() -> work.removeFile(other.getId(), id));

		administration.cancel(internshipId);
		refused(BusinessRule.INTERNSHIP_NOT_IN_PROGRESS, () -> work.removeFile(student.getId(), id));
	}

	private static FileUpload pdf(String name) {
		return new FileUpload(name, TestFiles.PDF);
	}

	private static void refused(BusinessRule rule, ThrowingCallable action) {
		assertThatExceptionOfType(BusinessRuleException.class).isThrownBy(action)
			.extracting(BusinessRuleException::getRule)
			.isEqualTo(rule);
	}

	private static void notFound(ThrowingCallable action) {
		assertThatExceptionOfType(ResourceNotFoundException.class).isThrownBy(action);
	}

	private void reload() {
		entityManager.flush();
		entityManager.clear();
	}

	private Internship internship() {
		return entityManager.find(Internship.class, internshipId);
	}

	private Long addStep(String title) {
		supervision.addStep(teacher.getId(), internshipId, new StepForm(title, null));
		entityManager.flush();
		return internship().getSteps().getLast().getId();
	}

	private Long planMeeting(LocalDateTime at) {
		supervision.planMeeting(teacher.getId(), internshipId, meetingAt(at));
		entityManager.flush();
		return internship().getMeetings().getLast().getId();
	}

	private InternshipForm internshipForm(Long studentId, Long supervisorId) {
		return new InternshipForm(studentId, company.getId(), supervisorId, "Sujet", null, TestData.START,
				TestData.START.plusMonths(3));
	}

	private static StudentForm studentForm(String email, String number) {
		return new StudentForm("Nouveau", "Nom", email, number, "Réseaux", true);
	}

	private static TeacherForm teacherForm(String email, boolean enabled) {
		return new TeacherForm("Nouveau", "Nom", email, "Réseaux", enabled);
	}

	private static MeetingForm meetingAt(LocalDateTime at) {
		return new MeetingForm(at, "Salle A", "Point");
	}

	private static ObservationForm remark() {
		return new ObservationForm(ObservationType.OBSERVATION, "Bon travail");
	}

	private static DeliverableForm deliverable() {
		return new DeliverableForm("Rapport", null, "https://exemple.test/rapport");
	}

}
