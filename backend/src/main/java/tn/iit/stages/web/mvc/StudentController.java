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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tn.iit.stages.dto.DeliverableForm;
import tn.iit.stages.dto.ProgressForm;
import tn.iit.stages.service.CurrentUserService;
import tn.iit.stages.service.CurrentUserService.CurrentUser;
import tn.iit.stages.service.InternshipService;
import tn.iit.stages.service.StudentWorkService;

@Controller
@RequestMapping("/etudiant")
class StudentController {

	private static final String HOME = "/etudiant";

	private static final String DELIVERABLES = "/etudiant?onglet=livrables";

	private static final String PROGRESS_FORM = "student/progress-form";

	private static final String DELIVERABLE_FORM = "student/deliverable-form";

	private final CurrentUserService currentUser;

	private final InternshipService internships;

	private final StudentWorkService work;

	StudentController(CurrentUserService currentUser, InternshipService internships, StudentWorkService work) {
		this.currentUser = currentUser;
		this.internships = internships;
		this.work = work;
	}

	@ModelAttribute("space")
	String space() {
		return "student";
	}

	@ModelAttribute("user")
	CurrentUser user() {
		return currentUser.student();
	}

	@GetMapping
	String internship(@RequestParam(defaultValue = "etapes") String onglet, @ModelAttribute("user") CurrentUser user,
			Model model) {
		return internships.findForStudent(user.id()).map(internship -> {
			model.addAttribute("internship", internship);
			model.addAttribute("tab", InternshipTab.of(onglet));
			model.addAttribute("base", HOME);
			return "internship";
		}).orElse("student/no-internship");
	}

	@GetMapping("/etapes/{id}")
	String declareProgress(@PathVariable Long id, @ModelAttribute("user") CurrentUser user, Model model) {
		model.addAttribute("form", work.progress(user.id(), id));
		return progressPage(id, user, model);
	}

	@PostMapping("/etapes/{id}")
	String declareProgress(@PathVariable Long id, @ModelAttribute("user") CurrentUser user,
			@Valid @ModelAttribute("form") ProgressForm form, BindingResult errors, Model model,
			RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, progressPage(id, user, model), HOME, "progress.declared",
				() -> work.declareProgress(user.id(), id, form));
	}

	@GetMapping("/livrables/nouveau")
	String submitDeliverable(Model model) {
		model.addAttribute("form", DeliverableForm.empty());
		return DELIVERABLE_FORM;
	}

	@PostMapping("/livrables/nouveau")
	String submitDeliverable(@ModelAttribute("user") CurrentUser user,
			@Valid @ModelAttribute("form") DeliverableForm form, BindingResult errors, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, DELIVERABLE_FORM, DELIVERABLES, "deliverable.created",
				() -> work.submitDeliverable(user.id(), form));
	}

	@GetMapping("/livrables/{id}")
	String editDeliverable(@PathVariable Long id, @ModelAttribute("user") CurrentUser user, Model model) {
		model.addAttribute("form", work.deliverable(user.id(), id));
		return deliverablePage(id, model);
	}

	@PostMapping("/livrables/{id}")
	String editDeliverable(@PathVariable Long id, @ModelAttribute("user") CurrentUser user,
			@Valid @ModelAttribute("form") DeliverableForm form, BindingResult errors, Model model,
			RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, deliverablePage(id, model), DELIVERABLES, "deliverable.updated",
				() -> work.updateDeliverable(user.id(), id, form));
	}

	private String progressPage(Long id, CurrentUser user, Model model) {
		model.addAttribute("id", id);
		model.addAttribute("stepTitle", work.stepTitle(user.id(), id));
		return PROGRESS_FORM;
	}

	private static String deliverablePage(Long id, Model model) {
		model.addAttribute("id", id);
		return DELIVERABLE_FORM;
	}

}
