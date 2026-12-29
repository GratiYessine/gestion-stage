package tn.iit.stages.web.mvc;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import tn.iit.stages.dto.CurrentUser;

@Controller
class HomeController {

	/**
	 * Leads each person to their own space. The login page also ends here.
	 */
	@GetMapping("/")
	String home(@AuthenticationPrincipal CurrentUser user) {
		return switch (user.getRole()) {
			case ADMIN -> "redirect:/admin";
			case TEACHER -> "redirect:/enseignant";
			case STUDENT -> "redirect:/etudiant";
		};
	}

	/**
	 * Shows the login page. Spring Security handles the submitted form.
	 */
	@GetMapping("/connexion")
	String login(@AuthenticationPrincipal CurrentUser user) {
		return user == null ? "login" : "redirect:/";
	}

}
