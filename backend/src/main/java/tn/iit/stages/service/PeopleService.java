package tn.iit.stages.service;

import static tn.iit.stages.exception.BusinessRuleException.require;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.Student;
import tn.iit.stages.domain.Teacher;
import tn.iit.stages.domain.User;
import tn.iit.stages.dto.StudentForm;
import tn.iit.stages.dto.TeacherForm;
import tn.iit.stages.exception.BusinessRule;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.repository.InternshipRepository;
import tn.iit.stages.repository.ObservationRepository;
import tn.iit.stages.repository.StudentRepository;
import tn.iit.stages.repository.TeacherRepository;
import tn.iit.stages.repository.UserRepository;

/**
 * Accounts of students and teachers. A new account has no password until an administrator
 * creates a temporary one.
 */
@Service
@Transactional
public class PeopleService {

	private final AccountService accounts;

	private final UserRepository users;

	private final StudentRepository students;

	private final TeacherRepository teachers;

	private final InternshipRepository internships;

	private final ObservationRepository observations;

	PeopleService(AccountService accounts, UserRepository users, StudentRepository students,
			TeacherRepository teachers, InternshipRepository internships, ObservationRepository observations) {
		this.accounts = accounts;
		this.users = users;
		this.students = students;
		this.teachers = teachers;
		this.internships = internships;
		this.observations = observations;
	}

	@Transactional(readOnly = true)
	public StudentForm student(Long id) {
		Student student = findStudent(id);
		return new StudentForm(student.getFirstName(), student.getLastName(), student.getEmail(),
				student.getStudentNumber(), student.getProgram(), student.isEnabled());
	}

	/**
	 * Returns the identifier of the new record.
	 */
	public Long createStudent(StudentForm form) {
		require(!users.existsByEmail(User.normalizeEmail(form.email())), BusinessRule.EMAIL_TAKEN);
		require(!students.existsByStudentNumber(form.studentNumber()), BusinessRule.STUDENT_NUMBER_TAKEN);
		return students.save(new Student(form.firstName(), form.lastName(), form.email(), form.studentNumber(),
				form.program())).getId();
	}

	public void updateStudent(Long id, StudentForm form) {
		Student student = findStudent(id);
		requireFreeEmail(form.email(), id);
		require(!students.existsByStudentNumberAndIdNot(form.studentNumber(), id), BusinessRule.STUDENT_NUMBER_TAKEN);
		student.update(form.firstName(), form.lastName(), form.email(), form.studentNumber(), form.program(),
				form.enabled());
	}

	/**
	 * Returns the new temporary password, which cannot be read again later.
	 */
	public String resetStudentPassword(Long id) {
		return accounts.issueTemporaryPassword(findStudent(id));
	}

	@Transactional(readOnly = true)
	public boolean canDeleteStudent(Long id) {
		return !internships.existsByStudentId(id);
	}

	public void deleteStudent(Long id) {
		Student student = findStudent(id);
		require(canDeleteStudent(id), BusinessRule.STUDENT_LINKED);
		students.delete(student);
	}

	@Transactional(readOnly = true)
	public TeacherForm teacher(Long id) {
		Teacher teacher = findTeacher(id);
		return new TeacherForm(teacher.getFirstName(), teacher.getLastName(), teacher.getEmail(),
				teacher.getDepartment(), teacher.isEnabled());
	}

	/**
	 * Returns the identifier of the new record.
	 */
	public Long createTeacher(TeacherForm form) {
		require(!users.existsByEmail(User.normalizeEmail(form.email())), BusinessRule.EMAIL_TAKEN);
		return teachers.save(new Teacher(form.firstName(), form.lastName(), form.email(), form.department())).getId();
	}

	public void updateTeacher(Long id, TeacherForm form) {
		Teacher teacher = findTeacher(id);
		requireFreeEmail(form.email(), id);
		teacher.update(form.firstName(), form.lastName(), form.email(), form.department(), form.enabled());
	}

	/**
	 * Returns the new temporary password, which cannot be read again later.
	 */
	public String resetTeacherPassword(Long id) {
		return accounts.issueTemporaryPassword(findTeacher(id));
	}

	@Transactional(readOnly = true)
	public boolean canDeleteTeacher(Long id) {
		return !internships.existsBySupervisorId(id) && !observations.existsByAuthorId(id);
	}

	public void deleteTeacher(Long id) {
		Teacher teacher = findTeacher(id);
		require(canDeleteTeacher(id), BusinessRule.TEACHER_LINKED);
		teachers.delete(teacher);
	}

	private void requireFreeEmail(String email, Long ownerId) {
		require(!users.existsByEmailAndIdNot(User.normalizeEmail(email), ownerId), BusinessRule.EMAIL_TAKEN);
	}

	private Student findStudent(Long id) {
		return students.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student " + id));
	}

	private Teacher findTeacher(Long id) {
		return teachers.findById(id).orElseThrow(() -> new ResourceNotFoundException("Teacher " + id));
	}

}
