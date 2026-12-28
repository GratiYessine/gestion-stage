package tn.iit.stages.service;

import static tn.iit.stages.exception.BusinessRuleException.require;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.Company;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.domain.InternshipStatus;
import tn.iit.stages.domain.Student;
import tn.iit.stages.domain.Teacher;
import tn.iit.stages.dto.InternshipForm;
import tn.iit.stages.exception.BusinessRule;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.repository.CompanyRepository;
import tn.iit.stages.repository.InternshipRepository;
import tn.iit.stages.repository.StudentRepository;
import tn.iit.stages.repository.TeacherRepository;

/**
 * What the administrator does with an internship: create, edit, assign a supervisor and
 * change the status.
 */
@Service
@Transactional
public class InternshipAdminService {

	private static final Set<InternshipStatus> CURRENT = EnumSet.allOf(InternshipStatus.class)
		.stream()
		.filter(InternshipStatus::isCurrent)
		.collect(Collectors.toUnmodifiableSet());

	private final InternshipRepository internships;

	private final StudentRepository students;

	private final TeacherRepository teachers;

	private final CompanyRepository companies;

	InternshipAdminService(InternshipRepository internships, StudentRepository students, TeacherRepository teachers,
			CompanyRepository companies) {
		this.internships = internships;
		this.students = students;
		this.teachers = teachers;
		this.companies = companies;
	}

	@Transactional(readOnly = true)
	public InternshipForm get(Long id) {
		Internship internship = findCurrent(id);
		Teacher supervisor = internship.getSupervisor();
		return new InternshipForm(internship.getStudent().getId(), internship.getCompany().getId(),
				supervisor == null ? null : supervisor.getId(), internship.getTitle(), internship.getDescription(),
				internship.getStartDate(), internship.getEndDate());
	}

	/**
	 * Returns the identifier of the new internship.
	 */
	public Long create(InternshipForm form) {
		Student student = students.findById(form.studentId())
			.orElseThrow(() -> new ResourceNotFoundException("Student " + form.studentId()));
		require(student.isEnabled(), BusinessRule.ACCOUNT_DISABLED);
		require(!internships.existsByStudentIdAndStatusIn(student.getId(), CURRENT),
				BusinessRule.STUDENT_ALREADY_PLACED);
		Internship internship = new Internship(student, findCompany(form.companyId()), form.title(),
				form.description(), form.startDate(), form.endDate());
		if (form.supervisorId() != null) {
			internship.assignSupervisor(findActiveTeacher(form.supervisorId()));
		}
		return internships.save(internship).getId();
	}

	public void update(Long id, InternshipForm form) {
		findCurrent(id).update(findCompany(form.companyId()), form.title(), form.description(), form.startDate(),
				form.endDate());
	}

	public void assignSupervisor(Long id, Long teacherId) {
		findCurrent(id).assignSupervisor(findActiveTeacher(teacherId));
	}

	public void start(Long id) {
		Internship internship = find(id);
		require(internship.getStatus() == InternshipStatus.PLANNED, BusinessRule.INVALID_STATUS_CHANGE);
		require(internship.getSupervisor() != null, BusinessRule.SUPERVISOR_REQUIRED);
		internship.start();
	}

	public void complete(Long id) {
		Internship internship = find(id);
		require(internship.getStatus() == InternshipStatus.IN_PROGRESS, BusinessRule.INVALID_STATUS_CHANGE);
		require(internship.allStepsValidated(), BusinessRule.STEPS_NOT_VALIDATED);
		internship.complete();
	}

	public void cancel(Long id) {
		Internship internship = find(id);
		require(internship.getStatus().isCurrent(), BusinessRule.INVALID_STATUS_CHANGE);
		internship.cancel();
	}

	private Internship find(Long id) {
		return internships.findById(id).orElseThrow(() -> new ResourceNotFoundException("Internship " + id));
	}

	private Internship findCurrent(Long id) {
		Internship internship = find(id);
		require(internship.getStatus().isCurrent(), BusinessRule.INTERNSHIP_CLOSED);
		return internship;
	}

	private Company findCompany(Long id) {
		return companies.findById(id).orElseThrow(() -> new ResourceNotFoundException("Company " + id));
	}

	private Teacher findActiveTeacher(Long id) {
		Teacher teacher = teachers.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Teacher " + id));
		require(teacher.isEnabled(), BusinessRule.ACCOUNT_DISABLED);
		return teacher;
	}

}
