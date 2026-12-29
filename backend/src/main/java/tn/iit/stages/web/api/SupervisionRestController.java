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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.dto.MeetingForm;
import tn.iit.stages.dto.MeetingReportForm;
import tn.iit.stages.dto.ObservationForm;
import tn.iit.stages.dto.StepForm;
import tn.iit.stages.service.SupervisionService;

/**
 * What a teacher does on an internship they supervise: steps, meetings and observations.
 */
@RestController
@RequestMapping("/api/teacher/internships/{internshipId}")
class SupervisionRestController {

	private final SupervisionService supervision;

	SupervisionRestController(SupervisionService supervision) {
		this.supervision = supervision;
	}

	@PostMapping("/steps")
	ResponseEntity<Void> addStep(@PathVariable Long internshipId, @AuthenticationPrincipal CurrentUser user,
			@Valid @RequestBody StepForm form) {
		return Created.at(supervision.addStep(user.getId(), internshipId, form));
	}

	@GetMapping("/steps/{stepId}")
	StepForm step(@PathVariable Long internshipId, @PathVariable Long stepId,
			@AuthenticationPrincipal CurrentUser user) {
		return supervision.step(user.getId(), internshipId, stepId);
	}

	@PutMapping("/steps/{stepId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void updateStep(@PathVariable Long internshipId, @PathVariable Long stepId,
			@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody StepForm form) {
		supervision.updateStep(user.getId(), internshipId, stepId, form);
	}

	@DeleteMapping("/steps/{stepId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void removeStep(@PathVariable Long internshipId, @PathVariable Long stepId,
			@AuthenticationPrincipal CurrentUser user) {
		supervision.removeStep(user.getId(), internshipId, stepId);
	}

	@PostMapping("/steps/{stepId}/validate")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void validateStep(@PathVariable Long internshipId, @PathVariable Long stepId,
			@AuthenticationPrincipal CurrentUser user) {
		supervision.validateStep(user.getId(), internshipId, stepId);
	}

	@PostMapping("/meetings")
	ResponseEntity<Void> planMeeting(@PathVariable Long internshipId, @AuthenticationPrincipal CurrentUser user,
			@Valid @RequestBody MeetingForm form) {
		return Created.at(supervision.planMeeting(user.getId(), internshipId, form));
	}

	@GetMapping("/meetings/{meetingId}")
	MeetingForm meeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@AuthenticationPrincipal CurrentUser user) {
		return supervision.meeting(user.getId(), internshipId, meetingId);
	}

	@PutMapping("/meetings/{meetingId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void updateMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody MeetingForm form) {
		supervision.updateMeeting(user.getId(), internshipId, meetingId, form);
	}

	@PostMapping("/meetings/{meetingId}/cancel")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void cancelMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@AuthenticationPrincipal CurrentUser user) {
		supervision.cancelMeeting(user.getId(), internshipId, meetingId);
	}

	@PutMapping("/meetings/{meetingId}/report")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void reportMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody MeetingReportForm form) {
		supervision.reportMeeting(user.getId(), internshipId, meetingId, form);
	}

	/**
	 * An observation is read with its internship and never changes, so it has no address of
	 * its own.
	 */
	@PostMapping("/observations")
	@ResponseStatus(HttpStatus.CREATED)
	void addObservation(@PathVariable Long internshipId, @AuthenticationPrincipal CurrentUser user,
			@Valid @RequestBody ObservationForm form) {
		supervision.addObservation(user.getId(), internshipId, form);
	}

}
