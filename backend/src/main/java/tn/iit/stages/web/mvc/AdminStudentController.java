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
import tn.iit.stages.dto.StudentForm;
import tn.iit.stages.service.AccountService;
import tn.iit.stages.service.PeopleService;

@Controller
@RequestMapping("/admin/etudiants")
class AdminStudentController extends AdminPages {

	private static final String LIST = "/admin/etudiants";

	private static final String FORM = "admin/student-form";

	private final PeopleService people;

	private final AccountService accounts;

	AdminStudentController(PeopleService people, AccountService accounts) {
		this.people = people;
		this.accounts = accounts;
	}

	@GetMapping("/nouveau")
	String create(Model model) {
		model.addAttribute("form", StudentForm.empty());
		return FORM;
	}

	@PostMapping("/nouveau")
	String create(@Valid @ModelAttribute("form") StudentForm form, BindingResult errors, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, FORM, LIST, "student.created", () -> people.createStudent(form));
	}

	@GetMapping("/{id}")
	String edit(@PathVariable Long id, Model model) {
		model.addAttribute("form", people.student(id));
		return editPage(id, model);
	}

	@PostMapping("/{id}")
	String edit(@PathVariable Long id, @Valid @ModelAttribute("form") StudentForm form, BindingResult errors,
			Model model, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, editPage(id, model), LIST, "student.updated",
				() -> people.updateStudent(id, form));
	}

	/**
	 * The password is shown once, on the next page.
	 */
	@PostMapping("/{id}/mot-de-passe")
	String resetPassword(@PathVariable Long id, RedirectAttributes redirect) {
		redirect.addFlashAttribute("temporaryPassword", people.resetStudentPassword(id));
		return "redirect:" + LIST + "/" + id;
	}

	@PostMapping("/{id}/suppression")
	String delete(@PathVariable Long id, RedirectAttributes redirect) {
		return Forms.act(redirect, LIST, "student.deleted", () -> people.deleteStudent(id));
	}

	private String editPage(Long id, Model model) {
		model.addAttribute("id", id);
		model.addAttribute("deletable", people.canDeleteStudent(id));
		model.addAttribute("passwordState", accounts.passwordState(id));
		return FORM;
	}

}
