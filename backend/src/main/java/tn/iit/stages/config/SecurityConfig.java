package tn.iit.stages.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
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
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.util.unit.DataSize;
import tn.iit.stages.domain.Role;
import tn.iit.stages.service.AccountService;

/**
 * Who can open which page. What a person can do inside their own space, for example only
 * on the internships they supervise, is checked by the services. The REST API has its own
 * rules in {@link ApiSecurityConfig}.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

	private static final String LOGIN = "/connexion";

	private static final String SESSION_ENDED = LOGIN + "?fin";

	private static final String FORGOTTEN_PASSWORD = "/mot-de-passe-oublie";

	private static final String CHANGE_PASSWORD = "/mot-de-passe";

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
	SecurityFilterChain pages(HttpSecurity http, AccountService accounts,
			@Value("${spring.servlet.multipart.max-file-size}") DataSize maxFileSize) throws Exception {
		return http
			.authorizeHttpRequests(requests -> requests
				.dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
				.requestMatchers(STATIC_FILES).permitAll()
				.requestMatchers(LOGIN, FORGOTTEN_PASSWORD, "/actuator/health").permitAll()
				.requestMatchers("/admin/**").hasRole(Role.ADMIN.name())
				.requestMatchers("/enseignant/**").hasRole(Role.TEACHER.name())
				.requestMatchers("/etudiant/**").hasRole(Role.STUDENT.name())
				.anyRequest().authenticated())
			.formLogin(login -> login.loginPage(LOGIN)
				.usernameParameter("email")
				.failureUrl(LOGIN + "?erreur"))
			.logout(logout -> logout.logoutUrl("/deconnexion").logoutSuccessUrl(LOGIN + "?deconnexion"))
			.exceptionHandling(errors -> errors.accessDeniedHandler(
					(request, response, ex) -> accessDenied(request, response, ex, maxFileSize)))
			.headers(headers -> headers.contentSecurityPolicy(policy -> policy.policyDirectives(CONTENT_POLICY))
				.referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.SAME_ORIGIN)))
			.addFilterBefore(new AccountSessionFilter(accounts,
					PathPatternRequestMatcher.withDefaults().matcher(CHANGE_PASSWORD),
					(request, response) -> response.sendRedirect(request.getContextPath() + SESSION_ENDED),
					(request, response) -> response.sendRedirect(request.getContextPath() + CHANGE_PASSWORD)),
					AuthorizationFilter.class)
			.build();
	}

	/**
	 * Two forms arrive without a valid CSRF token although nothing is forbidden. After the
	 * end of the session, the person has to log in again. With a file that is too large, the
	 * server reads no field at all, so not the token either.
	 */
	private static void accessDenied(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException ex, DataSize maxFileSize) throws IOException {
		if (ex instanceof CsrfException && SecurityContextHolder.getContext().getAuthentication() == null) {
			response.sendRedirect(request.getContextPath() + SESSION_ENDED);
		}
		else if (ex instanceof CsrfException && request.getContentLengthLong() > maxFileSize.toBytes()) {
			response.sendError(HttpStatus.CONTENT_TOO_LARGE.value());
		}
		else {
			response.sendError(HttpStatus.FORBIDDEN.value());
		}
	}

}
