package tn.iit.stages.web.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.dto.PasswordForm;
import tn.iit.stages.dto.PasswordRequestForm;
import tn.iit.stages.dto.SessionUser;
import tn.iit.stages.service.AccountService;

/**
 * The person who is logged in or wants to be, whatever their role. Spring Security itself handles the
 * login (POST /api/session) and the logout (DELETE /api/session).
 */
@RestController
@RequestMapping("/api")
class SessionRestController {

	private final AccountService accounts;

	SessionRestController(AccountService accounts) {
		this.accounts = accounts;
	}

	@GetMapping("/session")
	SessionUser session(@AuthenticationPrincipal CurrentUser user) {
		return SessionUser.of(user);
	}

	/**
	 * After a change, all the sessions of the account end, including this one.
	 */
	@PutMapping("/password")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void changePassword(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody PasswordForm form,
			Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
		accounts.changePassword(user.getId(), form);
		new SecurityContextLogoutHandler().logout(request, response, authentication);
	}

	/**
	 * Open without login. Gives the same answer whether the email has an account or not.
	 */
	@PostMapping("/password-requests")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void requestPassword(@Valid @RequestBody PasswordRequestForm form) {
		accounts.requestPassword(form);
	}

}
