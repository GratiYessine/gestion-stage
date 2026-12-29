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
import tn.iit.stages.dto.TeacherForm;
import tn.iit.stages.service.AccountService;
import tn.iit.stages.service.PeopleService;

@Controller
@RequestMapping("/admin/enseignants")
class AdminTeacherController extends AdminPages {

	private static final String LIST = "/admin/enseignants";

	private static final String FORM = "admin/teacher-form";

	private final PeopleService people;

	private final AccountService accounts;

	AdminTeacherController(PeopleService people, AccountService accounts) {
		this.people = people;
		this.accounts = accounts;
	}

	@GetMapping("/nouveau")
	String create(Model model) {
		model.addAttribute("form", TeacherForm.empty());
		return FORM;
	}

	@PostMapping("/nouveau")
	String create(@Valid @ModelAttribute("form") TeacherForm form, BindingResult errors, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, FORM, LIST, "teacher.created", () -> people.createTeacher(form));
	}

	@GetMapping("/{id}")
	String edit(@PathVariable Long id, Model model) {
		model.addAttribute("form", people.teacher(id));
		return editPage(id, model);
	}

	@PostMapping("/{id}")
	String edit(@PathVariable Long id, @Valid @ModelAttribute("form") TeacherForm form, BindingResult errors,
			Model model, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, editPage(id, model), LIST, "teacher.updated",
				() -> people.updateTeacher(id, form));
	}

	/**
	 * The password is shown once, on the next page.
	 */
	@PostMapping("/{id}/mot-de-passe")
	String resetPassword(@PathVariable Long id, RedirectAttributes redirect) {
		redirect.addFlashAttribute("temporaryPassword", people.resetTeacherPassword(id));
		return "redirect:" + LIST + "/" + id;
	}

	@PostMapping("/{id}/suppression")
	String delete(@PathVariable Long id, RedirectAttributes redirect) {
		return Forms.act(redirect, LIST, "teacher.deleted", () -> people.deleteTeacher(id));
	}

	private String editPage(Long id, Model model) {
		model.addAttribute("id", id);
		model.addAttribute("deletable", people.canDeleteTeacher(id));
		model.addAttribute("passwordState", accounts.passwordState(id));
		return FORM;
	}

}
