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
import tn.iit.stages.dto.StudentForm;
import tn.iit.stages.dto.StudentSummary;
import tn.iit.stages.dto.TemporaryPassword;
import tn.iit.stages.service.AccountService;
import tn.iit.stages.service.DirectoryService;
import tn.iit.stages.service.PeopleService;

@RestController
@RequestMapping("/api/admin/students")
class AdminStudentRestController {

	private final DirectoryService directory;

	private final PeopleService people;

	private final AccountService accounts;

	AdminStudentRestController(DirectoryService directory, PeopleService people, AccountService accounts) {
		this.directory = directory;
		this.people = people;
		this.accounts = accounts;
	}

	/**
	 * All the students, or only those who can receive a new internship.
	 */
	@GetMapping
	List<StudentSummary> students(@RequestParam(defaultValue = "false") boolean toPlace) {
		return toPlace ? directory.studentsToPlace() : directory.students();
	}

	@PostMapping
	ResponseEntity<Void> create(@Valid @RequestBody StudentForm form) {
		return Created.at(people.createStudent(form));
	}

	@GetMapping("/{id}")
	AccountDetails<StudentForm> student(@PathVariable Long id) {
		return new AccountDetails<>(people.student(id), accounts.passwordState(id), people.canDeleteStudent(id));
	}

	@PutMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void update(@PathVariable Long id, @Valid @RequestBody StudentForm form) {
		people.updateStudent(id, form);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void delete(@PathVariable Long id) {
		people.deleteStudent(id);
	}

	/**
	 * Replaces the password. The answer is the only time the new one can be read.
	 */
	@PostMapping("/{id}/temporary-password")
	TemporaryPassword resetPassword(@PathVariable Long id) {
		return new TemporaryPassword(people.resetStudentPassword(id));
	}

}
