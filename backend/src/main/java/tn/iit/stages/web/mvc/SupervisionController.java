package tn.iit.stages.web.mvc;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.dto.InternshipDetails;
import tn.iit.stages.dto.MeetingForm;
import tn.iit.stages.dto.MeetingReportForm;
import tn.iit.stages.dto.ObservationForm;
import tn.iit.stages.dto.StepForm;
import tn.iit.stages.service.CurrentUserService;
import tn.iit.stages.service.CurrentUserService.CurrentUser;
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

	SupervisionController(CurrentUserService currentUser, InternshipService internships,
			SupervisionService supervision) {
		super(currentUser);
		this.internships = internships;
		this.supervision = supervision;
	}

	/**
	 * Runs before every method: an internship of another teacher is "not found".
	 */
	@ModelAttribute("internship")
	InternshipDetails internship(@PathVariable Long internshipId, @ModelAttribute("user") CurrentUser user) {
		return internships.getSupervised(internshipId, user.id());
	}

	@GetMapping("/etapes/nouveau")
	String addStep(Model model) {
		model.addAttribute("form", StepForm.empty());
		return STEP_FORM;
	}

	@PostMapping("/etapes/nouveau")
	String addStep(@PathVariable Long internshipId, @ModelAttribute("user") CurrentUser user,
			@Valid @ModelAttribute("form") StepForm form, BindingResult errors, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, STEP_FORM, steps(internshipId), "step.created",
				() -> supervision.addStep(user.id(), internshipId, form));
	}

	@GetMapping("/etapes/{stepId}")
	String editStep(@PathVariable Long internshipId, @PathVariable Long stepId,
			@ModelAttribute("user") CurrentUser user, Model model) {
		model.addAttribute("form", supervision.step(user.id(), internshipId, stepId));
		return stepPage(stepId, model);
	}

	@PostMapping("/etapes/{stepId}")
	String editStep(@PathVariable Long internshipId, @PathVariable Long stepId,
			@ModelAttribute("user") CurrentUser user, @Valid @ModelAttribute("form") StepForm form,
			BindingResult errors, Model model, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, stepPage(stepId, model), steps(internshipId), "step.updated",
				() -> supervision.updateStep(user.id(), internshipId, stepId, form));
	}

	@PostMapping("/etapes/{stepId}/validation")
	String validateStep(@PathVariable Long internshipId, @PathVariable Long stepId,
			@ModelAttribute("user") CurrentUser user, RedirectAttributes redirect) {
		return Forms.act(redirect, steps(internshipId), "step.validated",
				() -> supervision.validateStep(user.id(), internshipId, stepId));
	}

	@PostMapping("/etapes/{stepId}/suppression")
	String removeStep(@PathVariable Long internshipId, @PathVariable Long stepId,
			@ModelAttribute("user") CurrentUser user, RedirectAttributes redirect) {
		return Forms.act(redirect, steps(internshipId), "step.deleted",
				() -> supervision.removeStep(user.id(), internshipId, stepId));
	}

	@GetMapping("/reunions/nouveau")
	String planMeeting(Model model) {
		model.addAttribute("form", MeetingForm.empty());
		return MEETING_FORM;
	}

	@PostMapping("/reunions/nouveau")
	String planMeeting(@PathVariable Long internshipId, @ModelAttribute("user") CurrentUser user,
			@Valid @ModelAttribute("form") MeetingForm form, BindingResult errors, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, MEETING_FORM, meetings(internshipId), "meeting.created",
				() -> supervision.planMeeting(user.id(), internshipId, form));
	}

	@GetMapping("/reunions/{meetingId}")
	String editMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@ModelAttribute("user") CurrentUser user, Model model) {
		model.addAttribute("form", supervision.meeting(user.id(), internshipId, meetingId));
		return meetingPage(MEETING_FORM, meetingId, model);
	}

	@PostMapping("/reunions/{meetingId}")
	String editMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@ModelAttribute("user") CurrentUser user, @Valid @ModelAttribute("form") MeetingForm form,
			BindingResult errors, Model model, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, meetingPage(MEETING_FORM, meetingId, model), meetings(internshipId),
				"meeting.updated", () -> supervision.updateMeeting(user.id(), internshipId, meetingId, form));
	}

	@PostMapping("/reunions/{meetingId}/annulation")
	String cancelMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@ModelAttribute("user") CurrentUser user, RedirectAttributes redirect) {
		return Forms.act(redirect, meetings(internshipId), "meeting.cancelled",
				() -> supervision.cancelMeeting(user.id(), internshipId, meetingId));
	}

	@GetMapping("/reunions/{meetingId}/compte-rendu")
	String reportMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@ModelAttribute("user") CurrentUser user, Model model) {
		model.addAttribute("form", supervision.report(user.id(), internshipId, meetingId));
		return meetingPage(REPORT_FORM, meetingId, model);
	}

	@PostMapping("/reunions/{meetingId}/compte-rendu")
	String reportMeeting(@PathVariable Long internshipId, @PathVariable Long meetingId,
			@ModelAttribute("user") CurrentUser user, @Valid @ModelAttribute("form") MeetingReportForm form,
			BindingResult errors, Model model, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, meetingPage(REPORT_FORM, meetingId, model), meetings(internshipId),
				"meeting.reported", () -> supervision.reportMeeting(user.id(), internshipId, meetingId, form));
	}

	@GetMapping("/observations/nouveau")
	String addObservation(Model model) {
		model.addAttribute("form", ObservationForm.empty());
		return OBSERVATION_FORM;
	}

	@PostMapping("/observations/nouveau")
	String addObservation(@PathVariable Long internshipId, @ModelAttribute("user") CurrentUser user,
			@Valid @ModelAttribute("form") ObservationForm form, BindingResult errors, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, OBSERVATION_FORM, page(internshipId) + "?onglet=observations",
				"observation.created", () -> supervision.addObservation(user.id(), internshipId, form));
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
