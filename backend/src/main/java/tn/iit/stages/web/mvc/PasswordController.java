package tn.iit.stages.web.mvc;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.beans.PropertyEditorSupport;
import java.util.Locale;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.dto.PasswordForm;
import tn.iit.stages.exception.BusinessRuleException;
import tn.iit.stages.service.AccountService;

/**
 * Lets each person choose their own password, whatever their role.
 */
@Controller
@RequestMapping("/mot-de-passe")
class PasswordController {

	private static final String FORM = "password-form";

	private final AccountService accounts;

	PasswordController(AccountService accounts) {
		this.accounts = accounts;
	}

	/**
	 * Unlike the other forms, keeps the spaces typed: they are part of the password.
	 */
	@InitBinder
	void keepSpaces(WebDataBinder binder) {
		binder.registerCustomEditor(String.class, new PropertyEditorSupport() {

			@Override
			public void setAsText(String text) {
				setValue(text);
			}

		});
	}

	@ModelAttribute("user")
	CurrentUser user(@AuthenticationPrincipal CurrentUser user) {
		return user;
	}

	/**
	 * No menu with a temporary password: every other page leads back to this one.
	 */
	@ModelAttribute("space")
	String space(@AuthenticationPrincipal CurrentUser user) {
		return user.isPasswordTemporary() ? null : user.getRole().name().toLowerCase(Locale.ROOT);
	}

	@GetMapping
	String change(Model model) {
		model.addAttribute("form", PasswordForm.empty());
		return FORM;
	}

	/**
	 * After a change, all the sessions of the account end, including this one.
	 */
	@PostMapping
	String change(@AuthenticationPrincipal CurrentUser user, @Valid @ModelAttribute("form") PasswordForm form,
			BindingResult errors, Authentication authentication, HttpServletRequest request,
			HttpServletResponse response) {
		if (errors.hasErrors()) {
			return FORM;
		}
		try {
			accounts.changePassword(user.getId(), form);
		}
		catch (BusinessRuleException ex) {
			errors.reject(Forms.messageKey(ex));
			return FORM;
		}
		new SecurityContextLogoutHandler().logout(request, response, authentication);
		return "redirect:/connexion?modifie";
	}

}
