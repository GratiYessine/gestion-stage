package tn.iit.stages.service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.Internship;
import tn.iit.stages.dto.CompanySummary;
import tn.iit.stages.dto.StudentSummary;
import tn.iit.stages.dto.TeacherSummary;
import tn.iit.stages.repository.CompanyRepository;
import tn.iit.stages.repository.InternshipRepository;
import tn.iit.stages.repository.InternshipSpecifications;
import tn.iit.stages.repository.StudentRepository;
import tn.iit.stages.repository.TeacherRepository;

/**
 * Lists of students, teachers and companies with their internships.
 */
@Service
@Transactional(readOnly = true)
public class DirectoryService {

	private static final Sort BY_NAME = Sort.by("lastName", "firstName");

	private final StudentRepository students;

	private final TeacherRepository teachers;

	private final CompanyRepository companies;

	private final InternshipRepository internships;

	private final InternshipMapper mapper;

	DirectoryService(StudentRepository students, TeacherRepository teachers, CompanyRepository companies,
			InternshipRepository internships, InternshipMapper mapper) {
		this.students = students;
		this.teachers = teachers;
		this.companies = companies;
		this.internships = internships;
		this.mapper = mapper;
	}

	public List<StudentSummary> students() {
		Map<Long, Internship> current = currentInternships().stream()
			.collect(Collectors.toMap(internship -> internship.getStudent().getId(), Function.identity()));
		return students.findAll(BY_NAME).stream().map(student -> {
			Internship internship = current.get(student.getId());
			return new StudentSummary(student.getId(), InternshipMapper.fullName(student), student.getStudentNumber(),
					student.getEmail(), student.getProgram(), student.isEnabled(),
					internship == null ? null : mapper.toSummary(internship));
		}).toList();
	}

	/**
	 * Active students who have no planned or current internship.
	 */
	public List<StudentSummary> studentsToPlace() {
		return students().stream().filter(student -> student.enabled() && student.internship() == null).toList();
	}

	/**
	 * Teachers who can be chosen as supervisors.
	 */
	public List<TeacherSummary> activeTeachers() {
		return teachers().stream().filter(TeacherSummary::enabled).toList();
	}

	public List<TeacherSummary> teachers() {
		Map<Long, Long> supervised = currentInternships().stream()
			.filter(internship -> internship.getSupervisor() != null)
			.collect(Collectors.groupingBy(internship -> internship.getSupervisor().getId(), Collectors.counting()));
		return teachers.findAll(BY_NAME)
			.stream()
			.map(teacher -> new TeacherSummary(teacher.getId(), InternshipMapper.fullName(teacher), teacher.getEmail(),
					teacher.getDepartment(), teacher.isEnabled(), supervised.getOrDefault(teacher.getId(), 0L)))
			.toList();
	}

	public List<CompanySummary> companies() {
		Map<Long, Long> current = countByCompany(currentInternships());
		Map<Long, Long> total = countByCompany(
				internships.findAll(Specification.unrestricted(), InternshipService.NEWEST_FIRST));
		return companies.findAll(Sort.by("name"))
			.stream()
			.map(company -> new CompanySummary(company.getId(), company.getName(), company.getSector(), company.getAddress(),
					company.getContactName(), company.getContactEmail(), company.getContactPhone(),
					current.getOrDefault(company.getId(), 0L), total.getOrDefault(company.getId(), 0L)))
			.toList();
	}

	private List<Internship> currentInternships() {
		return internships.findAll(InternshipSpecifications.current(), InternshipService.NEWEST_FIRST);
	}

	private static Map<Long, Long> countByCompany(List<Internship> internships) {
		return internships.stream()
			.collect(Collectors.groupingBy(internship -> internship.getCompany().getId(), Collectors.counting()));
	}

}
