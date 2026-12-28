package tn.iit.stages.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.User;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.repository.StudentRepository;
import tn.iit.stages.repository.TeacherRepository;

/**
 * Says who is using the teacher and student spaces. There is no login yet, so it returns
 * the first teacher and the first student. The login step replaces it with the
 * authenticated user.
 */
@Service
@Transactional(readOnly = true)
public class CurrentUserService {

	private static final PageRequest FIRST = PageRequest.of(0, 1, Sort.by("id"));

	private final TeacherRepository teachers;

	private final StudentRepository students;

	CurrentUserService(TeacherRepository teachers, StudentRepository students) {
		this.teachers = teachers;
		this.students = students;
	}

	public CurrentUser teacher() {
		return teachers.findAll(FIRST)
			.stream()
			.findFirst()
			.map(CurrentUserService::toCurrentUser)
			.orElseThrow(() -> new ResourceNotFoundException("No teacher"));
	}

	public CurrentUser student() {
		return students.findAll(FIRST)
			.stream()
			.findFirst()
			.map(CurrentUserService::toCurrentUser)
			.orElseThrow(() -> new ResourceNotFoundException("No student"));
	}

	private static CurrentUser toCurrentUser(User user) {
		return new CurrentUser(user.getId(), InternshipMapper.fullName(user));
	}

	public record CurrentUser(Long id, String name) {
	}

}
