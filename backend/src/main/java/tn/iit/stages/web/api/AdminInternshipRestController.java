package tn.iit.stages.web.api;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.InternshipDetails;
import tn.iit.stages.dto.InternshipFilter;
import tn.iit.stages.dto.InternshipForm;
import tn.iit.stages.dto.InternshipSummary;
import tn.iit.stages.dto.SupervisorForm;
import tn.iit.stages.service.DeliverableFileService;
import tn.iit.stages.service.InternshipAdminService;
import tn.iit.stages.service.InternshipService;
import tn.iit.stages.web.FileTransfer;

@RestController
@RequestMapping("/api/admin/internships")
class AdminInternshipRestController {

	private final InternshipAdminService administration;

	private final InternshipService internships;

	private final DeliverableFileService files;

	AdminInternshipRestController(InternshipAdminService administration, InternshipService internships,
			DeliverableFileService files) {
		this.administration = administration;
		this.internships = internships;
		this.files = files;
	}

	@GetMapping
	List<InternshipSummary> search(@ModelAttribute InternshipFilter filter) {
		return internships.search(filter);
	}

	@PostMapping
	ResponseEntity<Void> create(@Valid @RequestBody InternshipForm form) {
		return Created.at(administration.create(form));
	}

	@GetMapping("/{id}")
	InternshipDetails internship(@PathVariable Long id) {
		return internships.get(id);
	}

	@GetMapping("/{id}/deliverables/{deliverableId}/file")
	ResponseEntity<byte[]> downloadFile(@PathVariable Long id, @PathVariable Long deliverableId) {
		return FileTransfer.send(files.forAdministrator(id, deliverableId));
	}

	/**
	 * The values to edit, with identifiers instead of names. Refused once the internship is
	 * closed.
	 */
	@GetMapping("/{id}/form")
	InternshipForm form(@PathVariable Long id) {
		return administration.get(id);
	}

	/**
	 * Changes neither the student nor the supervisor.
	 */
	@PutMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void update(@PathVariable Long id, @Valid @RequestBody InternshipForm form) {
		administration.update(id, form);
	}

	@PutMapping("/{id}/supervisor")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void assignSupervisor(@PathVariable Long id, @Valid @RequestBody SupervisorForm form) {
		administration.assignSupervisor(id, form.supervisorId());
	}

	@PostMapping("/{id}/start")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void start(@PathVariable Long id) {
		administration.start(id);
	}

	@PostMapping("/{id}/complete")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void complete(@PathVariable Long id) {
		administration.complete(id);
	}

	@PostMapping("/{id}/cancel")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void cancel(@PathVariable Long id) {
		administration.cancel(id);
	}

}
