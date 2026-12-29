package tn.iit.stages.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.service.AccountService;

/**
 * Checks the account at each request, because a session can outlive it: ends the session
 * when the account was disabled or its password replaced, and asks the owner of a
 * temporary password to choose their own before anything else. The pages and the API each
 * have their own answer. Not a bean: Spring Boot would also run it outside the security
 * chain.
 */
class AccountSessionFilter extends OncePerRequestFilter {

	private final AccountService accounts;

	private final RequestMatcher staticFiles = new OrRequestMatcher(Arrays.stream(SecurityConfig.STATIC_FILES)
		.<RequestMatcher>map(PathPatternRequestMatcher.withDefaults()::matcher)
		.toList());

	private final RequestMatcher openWithTemporaryPassword;

	private final Answer sessionEnded;

	private final Answer temporaryPassword;

	AccountSessionFilter(AccountService accounts, RequestMatcher openWithTemporaryPassword, Answer sessionEnded,
			Answer temporaryPassword) {
		this.accounts = accounts;
		this.openWithTemporaryPassword = openWithTemporaryPassword;
		this.sessionEnded = sessionEnded;
		this.temporaryPassword = temporaryPassword;
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return staticFiles.matches(request);
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.getPrincipal() instanceof CurrentUser user) {
			if (!accounts.isStillValid(user)) {
				new SecurityContextLogoutHandler().logout(request, response, authentication);
				sessionEnded.send(request, response);
				return;
			}
			if (user.isPasswordTemporary() && !openWithTemporaryPassword.matches(request)) {
				temporaryPassword.send(request, response);
				return;
			}
		}
		chain.doFilter(request, response);
	}

	@FunctionalInterface
	interface Answer {

		void send(HttpServletRequest request, HttpServletResponse response) throws IOException;

	}

}
