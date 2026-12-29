package tn.iit.stages.web.api;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.dto.DeliverableForm;
import tn.iit.stages.dto.FileUpload;
import tn.iit.stages.dto.InternshipDetails;
import tn.iit.stages.dto.ProgressForm;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.service.DeliverableFileService;
import tn.iit.stages.service.InternshipService;
import tn.iit.stages.service.StudentWorkService;
import tn.iit.stages.web.FileTransfer;

/**
 * What a student reads and declares about their own internship.
 */
@RestController
@RequestMapping("/api/student")
class StudentRestController {

	private final InternshipService internships;

	private final StudentWorkService work;

	private final DeliverableFileService files;

	StudentRestController(InternshipService internships, StudentWorkService work, DeliverableFileService files) {
		this.internships = internships;
		this.work = work;
		this.files = files;
	}

	/**
	 * Answers 404 while the student has no internship.
	 */
	@GetMapping("/internship")
	InternshipDetails internship(@AuthenticationPrincipal CurrentUser user) {
		return internships.findForStudent(user.getId())
			.orElseThrow(() -> new ResourceNotFoundException("Internship of student " + user.getId()));
	}

	@PutMapping("/steps/{stepId}/progress")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void declareProgress(@PathVariable Long stepId, @AuthenticationPrincipal CurrentUser user,
			@Valid @RequestBody ProgressForm form) {
		work.declareProgress(user.getId(), stepId, form);
	}

	@PostMapping("/deliverables")
	ResponseEntity<Void> submitDeliverable(@AuthenticationPrincipal CurrentUser user,
			@Valid @RequestBody DeliverableForm form) {
		return Created.at(work.submitDeliverable(user.getId(), form));
	}

	@GetMapping("/deliverables/{deliverableId}")
	DeliverableForm deliverable(@PathVariable Long deliverableId, @AuthenticationPrincipal CurrentUser user) {
		return work.deliverable(user.getId(), deliverableId);
	}

	@PutMapping("/deliverables/{deliverableId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void updateDeliverable(@PathVariable Long deliverableId, @AuthenticationPrincipal CurrentUser user,
			@Valid @RequestBody DeliverableForm form) {
		work.updateDeliverable(user.getId(), deliverableId, form);
	}

	@GetMapping("/deliverables/{deliverableId}/file")
	ResponseEntity<byte[]> downloadFile(@PathVariable Long deliverableId, @AuthenticationPrincipal CurrentUser user) {
		return FileTransfer.send(files.forStudent(user.getId(), deliverableId));
	}

	/**
	 * Receives the file as a form ("multipart/form-data"), unlike the other values.
	 */
	@PutMapping("/deliverables/{deliverableId}/file")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void attachFile(@PathVariable Long deliverableId, @AuthenticationPrincipal CurrentUser user,
			@RequestPart MultipartFile file) throws MissingServletRequestPartException {
		FileUpload upload = FileTransfer.receive(file);
		if (upload == null) {
			throw new MissingServletRequestPartException("file");
		}
		work.attachFile(user.getId(), deliverableId, upload);
	}

	@DeleteMapping("/deliverables/{deliverableId}/file")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void removeFile(@PathVariable Long deliverableId, @AuthenticationPrincipal CurrentUser user) {
		work.removeFile(user.getId(), deliverableId);
	}

}
