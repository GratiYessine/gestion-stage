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
import tn.iit.stages.dto.CompanyForm;
import tn.iit.stages.service.CompanyService;

@Controller
@RequestMapping("/admin/entreprises")
class AdminCompanyController extends AdminPages {

	private static final String LIST = "/admin/entreprises";

	private static final String FORM = "admin/company-form";

	private final CompanyService companies;

	AdminCompanyController(CompanyService companies) {
		this.companies = companies;
	}

	@GetMapping("/nouveau")
	String create(Model model) {
		model.addAttribute("form", CompanyForm.empty());
		return FORM;
	}

	@PostMapping("/nouveau")
	String create(@Valid @ModelAttribute("form") CompanyForm form, BindingResult errors, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, FORM, LIST, "company.created", () -> companies.create(form));
	}

	@GetMapping("/{id}")
	String edit(@PathVariable Long id, Model model) {
		model.addAttribute("form", companies.get(id));
		return editPage(id, model);
	}

	@PostMapping("/{id}")
	String edit(@PathVariable Long id, @Valid @ModelAttribute("form") CompanyForm form, BindingResult errors,
			Model model, RedirectAttributes redirect) {
		return Forms.submit(errors, redirect, editPage(id, model), LIST, "company.updated",
				() -> companies.update(id, form));
	}

	@PostMapping("/{id}/suppression")
	String delete(@PathVariable Long id, RedirectAttributes redirect) {
		return Forms.act(redirect, LIST, "company.deleted", () -> companies.delete(id));
	}

	private String editPage(Long id, Model model) {
		model.addAttribute("id", id);
		model.addAttribute("deletable", companies.canDelete(id));
		return FORM;
	}

}
