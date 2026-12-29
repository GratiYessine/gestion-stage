package tn.iit.stages.web.api;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.AccountDetails;
import tn.iit.stages.dto.TeacherForm;
import tn.iit.stages.dto.TeacherSummary;
import tn.iit.stages.dto.TemporaryPassword;
import tn.iit.stages.service.AccountService;
import tn.iit.stages.service.DirectoryService;
import tn.iit.stages.service.PeopleService;

@RestController
@RequestMapping("/api/admin/teachers")
class AdminTeacherRestController {

	private final DirectoryService directory;

	private final PeopleService people;

	private final AccountService accounts;

	AdminTeacherRestController(DirectoryService directory, PeopleService people, AccountService accounts) {
		this.directory = directory;
		this.people = people;
		this.accounts = accounts;
	}

	/**
	 * All the teachers, or only those who can supervise an internship.
	 */
	@GetMapping
	List<TeacherSummary> teachers(@RequestParam(defaultValue = "false") boolean active) {
		return active ? directory.activeTeachers() : directory.teachers();
	}

	@PostMapping
	ResponseEntity<Void> create(@Valid @RequestBody TeacherForm form) {
		return Created.at(people.createTeacher(form));
	}

	@GetMapping("/{id}")
	AccountDetails<TeacherForm> teacher(@PathVariable Long id) {
		return new AccountDetails<>(people.teacher(id), accounts.passwordState(id), people.canDeleteTeacher(id));
	}

	@PutMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void update(@PathVariable Long id, @Valid @RequestBody TeacherForm form) {
		people.updateTeacher(id, form);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable Long id) {
		people.deleteTeacher(id);
	}

	/**
	 * Replaces the password. The answer is the only time the new one can be read.
	 */
	@PostMapping("/{id}/temporary-password")
	TemporaryPassword resetPassword(@PathVariable Long id) {
		return new TemporaryPassword(people.resetTeacherPassword(id));
	}

}
