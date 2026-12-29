package tn.iit.stages.web.mvc;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.dto.InternshipDetails;
import tn.iit.stages.dto.MeetingForm;
import tn.iit.stages.dto.MeetingReportForm;
import tn.iit.stages.dto.ObservationForm;
import tn.iit.stages.dto.StepForm;
import tn.iit.stages.service.InternshipService;
import tn.iit.stages.service.SupervisionService;

/**
 * Follow-up of one internship by its supervisor: steps, meetings and observations.
 */
@Controller
@RequestMapping("/enseignant/stages/{internshipId}")
class SupervisionController extends TeacherPages {

	private static final String STEP_FORM = "teacher/step-form";

	private static final String MEETING_FORM = "teacher/meeting-form";

	private static final String REPORT_FORM = "teacher/report-form";

	private static final String OBSERVATION_FORM = "teacher/observation-form";

	private final InternshipService internships;

	private final SupervisionService supervision;

	SupervisionController(InternshipService internships,
			SupervisionService supervision) {
		this.internships = internships;
		this.supervision = supervision;
	}

	/**
	 * Runs before every method: an internship of another teacher is "not found".
	 */
	@ModelAttribute("internship")
	InternshipDetails internship(@PathVariable Long internshipId, @AuthenticationPrincipal CurrentUser user) {
		return internships.getSupervised(internshipId, user.getId());
	}

	@GetMapping("/etapes/nouveau")
	String addStep(Model model) {
		model.addAttribute("form", StepForm.empty());
		return STEP_FORM;
	}

	@PostMapping("/etapes/nouveau")
	String addStep(@PathVariable Long internshipId, @AuthenticationPrincipal CurrentUser user,
			@Valid @ModelAttribute("form") StepForm form, BindingResult errors, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, STEP_FORM, steps(internshipId), "step.created",
				() -> supervision.addStep(user.getId(), internshipId, form));
	}

	@GetMapping("/etapes/{stepId}")
	String editStep(@PathVariable Long internshipId, @PathVariable Long stepId,
			@AuthenticationPrincipal CurrentUser user, Model model) {
		model.addAttribute("form", supervision.step(user.getId(), internshipId, stepId));
		return stepPage(stepId, model);
	}

	@PostMapping("/etapes/{stepId}")
	String editStep(@PathVariable Long internshipId, @PathVariable Long stepId,
			@AuthenticationPrincipal CurrentUser user, @Valid @ModelAttribute("form") StepForm form,
			BindingResult errors, Model model, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, stepPage(stepId, model), steps(internshipId), "step.updated",
				() -> supervision.updateStep(user.getId(), internshipId, stepId, form));
	}

	@PostMapping("/etapes/{stepId}/validation")
	String validateStep(@PathVariable Long internshipId, @PathVariable Long stepId,
			@AuthenticationPrincipal CurrentUser user, RedirectAttributes redirect) {
		return Forms.act(redirect, steps(internshipId), "step.validated",
				() -> supervision.validateStep(user.getId(), internshipId, stepId));
	}

	@PostMapping("/etapes/{stepId}/suppression")
	String removeStep(@PathVariable Long internshipId, @PathVariable Long stepId,
			@AuthenticationPrincipal CurrentUser user, RedirectAttributes redirect) {
		return Forms.act(redirect, steps(internshipId), "step.deleted",
				() -> supervision.removeStep(user.getId(), internshipId, stepId));
	}

	@GetMapping("/reunions/nouveau")
	String planMeeting(Model model) {
		model.addAttribute("form", MeetingForm.empty());
		return MEETING_FORM;
	}

	@PostMapping("/reunions/nouveau")
	String planMeeting(@PathVariable Long internshipId, @AuthenticationPrincipal CurrentUser user,
			@Valid @ModelAttribute("form") MeetingForm form, BindingResult errors, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, MEETING_FORM, meetings(internshipId), "meeting.created",
				() -> supervision.planMeeting(user.getId(), internshipId, form));
	}

	@GetMapping("/reunions/{meetingId}")
	String editMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@AuthenticationPrincipal CurrentUser user, Model model) {
		model.addAttribute("form", supervision.meeting(user.getId(), internshipId, meetingId));
		return meetingPage(MEETING_FORM, meetingId, model);
	}

	@PostMapping("/reunions/{meetingId}")
	String editMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@AuthenticationPrincipal CurrentUser user, @Valid @ModelAttribute("form") MeetingForm form,
			BindingResult errors, Model model, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, meetingPage(MEETING_FORM, meetingId, model), meetings(internshipId),
				"meeting.updated", () -> supervision.updateMeeting(user.getId(), internshipId, meetingId, form));
	}

	@PostMapping("/reunions/{meetingId}/annulation")
	String cancelMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@AuthenticationPrincipal CurrentUser user, RedirectAttributes redirect) {
		return Forms.act(redirect, meetings(internshipId), "meeting.cancelled",
				() -> supervision.cancelMeeting(user.getId(), internshipId, meetingId));
	}

	@GetMapping("/reunions/{meetingId}/compte-rendu")
	String reportMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@AuthenticationPrincipal CurrentUser user, Model model) {
		model.addAttribute("form", supervision.report(user.getId(), internshipId, meetingId));
		return meetingPage(REPORT_FORM, meetingId, model);
	}

	@PostMapping("/reunions/{meetingId}/compte-rendu")
	String reportMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@AuthenticationPrincipal CurrentUser user, @Valid @ModelAttribute("form") MeetingReportForm form,
			BindingResult errors, Model model, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, meetingPage(REPORT_FORM, meetingId, model), meetings(internshipId),
				"meeting.reported", () -> supervision.reportMeeting(user.getId(), internshipId, meetingId, form));
	}

	@GetMapping("/observations/nouveau")
	String addObservation(Model model) {
		model.addAttribute("form", ObservationForm.empty());
		return OBSERVATION_FORM;
	}

	@PostMapping("/observations/nouveau")
	String addObservation(@PathVariable Long internshipId, @AuthenticationPrincipal CurrentUser user,
			@Valid @ModelAttribute("form") ObservationForm form, BindingResult errors, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, OBSERVATION_FORM, page(internshipId) + "?onglet=observations",
				"observation.created", () -> supervision.addObservation(user.getId(), internshipId, form));
	}

	private static String stepPage(Long stepId, Model model) {
		model.addAttribute("id", stepId);
		return STEP_FORM;
	}

	private static String meetingPage(String view, Long meetingId, Model model) {
		model.addAttribute("id", meetingId);
		return view;
	}

	private static String page(Long internshipId) {
		return "/enseignant/stages/" + internshipId;
	}

	private static String steps(Long internshipId) {
		return page(internshipId);
	}

	private static String meetings(Long internshipId) {
		return page(internshipId) + "?onglet=reunions";
	}

}
