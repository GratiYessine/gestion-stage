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
import tn.iit.stages.dto.InternshipForm;
import tn.iit.stages.service.DirectoryService;
import tn.iit.stages.service.InternshipAdminService;
import tn.iit.stages.service.InternshipService;

@Controller
@RequestMapping("/admin/stages")
class AdminInternshipController extends AdminPages {

	private static final String FORM = "admin/internship-form";

	private final InternshipAdminService administration;

	private final InternshipService internships;

	private final DirectoryService directory;

	AdminInternshipController(InternshipAdminService administration, InternshipService internships,
			DirectoryService directory) {
		this.administration = administration;
		this.internships = internships;
		this.directory = directory;
	}

	@GetMapping("/nouveau")
	String create(Model model) {
		model.addAttribute("form", InternshipForm.empty());
		return createPage(model);
	}

	@PostMapping("/nouveau")
	String create(@Valid @ModelAttribute("form") InternshipForm form, BindingResult errors, Model model,
			RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, createPage(model), "/admin/stages", "internship.created",
				() -> administration.create(form));
	}

	@GetMapping("/{id}/modifier")
	String edit(@PathVariable Long id, Model model) {
		model.addAttribute("form", administration.get(id));
		return editPage(id, model);
	}

	@PostMapping("/{id}/modifier")
	String edit(@PathVariable Long id, @Valid @ModelAttribute("form") InternshipForm form, BindingResult errors,
			Model model, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, editPage(id, model), page(id), "internship.updated",
				() -> administration.update(id, form));
	}

	@PostMapping("/{id}/encadrant")
	String assignSupervisor(@PathVariable Long id, @RequestParam Long supervisorId, RedirectAttributes redirect) {
		return Forms.act(redirect, page(id), "supervisor.assigned",
				() -> administration.assignSupervisor(id, supervisorId));
	}

	@PostMapping("/{id}/demarrage")
	String start(@PathVariable Long id, RedirectAttributes redirect) {
		return Forms.act(redirect, page(id), "internship.started", () -> administration.start(id));
	}

	@PostMapping("/{id}/cloture")
	String complete(@PathVariable Long id, RedirectAttributes redirect) {
		return Forms.act(redirect, page(id), "internship.completed", () -> administration.complete(id));
	}

	@PostMapping("/{id}/annulation")
	String cancel(@PathVariable Long id, RedirectAttributes redirect) {
		return Forms.act(redirect, page(id), "internship.cancelled", () -> administration.cancel(id));
	}

	private String createPage(Model model) {
		model.addAttribute("students", directory.studentsToPlace());
		model.addAttribute("teachers", directory.activeTeachers());
		model.addAttribute("companies", directory.companies());
		return FORM;
	}

	private String editPage(Long id, Model model) {
		model.addAttribute("id", id);
		model.addAttribute("studentName", internships.get(id).summary().studentName());
		model.addAttribute("companies", directory.companies());
		return FORM;
	}

	private static String page(Long id) {
		return "/admin/stages/" + id;
	}

}
