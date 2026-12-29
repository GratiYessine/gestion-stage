package tn.iit.stages.web.mvc;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.dto.PasswordRequestForm;
import tn.iit.stages.service.AccountService;

/**
 * Open to everyone, like the login page: a forgotten password is reported to the
 * administration, which gives a temporary one.
 */
@Controller
@RequestMapping("/mot-de-passe-oublie")
class PasswordRequestController {

	private static final String FORM = "password-request";

	private final AccountService accounts;

	PasswordRequestController(AccountService accounts) {
		this.accounts = accounts;
	}

	@GetMapping
	String request(@AuthenticationPrincipal CurrentUser user, Model model) {
		if (user != null) {
			return "redirect:/";
		}
		model.addAttribute("form", PasswordRequestForm.empty());
		return FORM;
	}

	/**
	 * Gives the same answer whether the email has an account or not.
	 */
	@PostMapping
	String request(@Valid @ModelAttribute("form") PasswordRequestForm form, BindingResult errors) {
		if (errors.hasErrors()) {
			return FORM;
		}
		accounts.requestPassword(form);
		return "redirect:/mot-de-passe-oublie?envoyee";
	}

}
