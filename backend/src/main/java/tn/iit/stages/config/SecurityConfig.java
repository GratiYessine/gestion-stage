package tn.iit.stages.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import tn.iit.stages.domain.Role;
import tn.iit.stages.service.AccountService;

/**
 * Who can open which address. What a person can do inside their own space, for example
 * only on the internships they supervise, is checked by the services.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

	static final String LOGIN = "/connexion";

	static final String SESSION_ENDED = LOGIN + "?fin";

	static final String[] STATIC_FILES = { "/css/**", "/js/**", "/icons.svg", "/favicon.svg" };

	/**
	 * Only files of this site, except the width of the progress bars, set in the pages.
	 */
	private static final String CONTENT_POLICY = "default-src 'self'; style-src-attr 'unsafe-inline'; "
			+ "object-src 'none'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'";

	@Bean
	static PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	SecurityFilterChain pages(HttpSecurity http, AccountService accounts) throws Exception {
		return http
			.authorizeHttpRequests(requests -> requests
				.dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
				.requestMatchers(STATIC_FILES).permitAll()
				.requestMatchers(LOGIN, "/actuator/health").permitAll()
				.requestMatchers("/admin/**").hasRole(Role.ADMIN.name())
				.requestMatchers("/enseignant/**").hasRole(Role.TEACHER.name())
				.requestMatchers("/etudiant/**").hasRole(Role.STUDENT.name())
				.anyRequest().authenticated())
			.formLogin(login -> login.loginPage(LOGIN)
				.usernameParameter("email")
				.failureUrl(LOGIN + "?erreur"))
			.logout(logout -> logout.logoutUrl("/deconnexion").logoutSuccessUrl(LOGIN + "?deconnexion"))
			.exceptionHandling(errors -> errors.accessDeniedHandler(SecurityConfig::accessDenied))
			.headers(headers -> headers.contentSecurityPolicy(policy -> policy.policyDirectives(CONTENT_POLICY))
				.referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.SAME_ORIGIN)))
			.addFilterBefore(new AccountSessionFilter(accounts), AuthorizationFilter.class)
			.build();
	}

	/**
	 * A form sent after the end of the session has no valid CSRF token any more: the
	 * person has to log in again, they did nothing forbidden.
	 */
	private static void accessDenied(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException ex) throws IOException {
		if (ex instanceof CsrfException && SecurityContextHolder.getContext().getAuthentication() == null) {
			response.sendRedirect(request.getContextPath() + SESSION_ENDED);
		}
		else {
			response.sendError(HttpStatus.FORBIDDEN.value());
		}
	}

}
