package tn.iit.stages.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import tn.iit.stages.domain.Role;
import tn.iit.stages.service.AccountService;

/**
 * Access to the REST API: the same accounts, roles and session as the pages, but a
 * refusal is a status and a JSON body instead of a page.
 */
@Configuration(proxyBeanMethods = false)
class ApiSecurityConfig {

	private static final String SESSION = "/api/session";

	private static final String PASSWORD = "/api/password";

	private static final String FORGOTTEN_PASSWORD = "/api/password-requests";

	/**
	 * No request is remembered for after the login: the login page would otherwise lead to
	 * an address of the API.
	 */
	@Bean
	@Order(1)
	SecurityFilterChain api(HttpSecurity http, AccountService accounts, ApiProblems problems) throws Exception {
		PathPatternRequestMatcher.Builder paths = PathPatternRequestMatcher.withDefaults();
		return http.securityMatcher("/api/**")
			.authorizeHttpRequests(requests -> requests
				.requestMatchers(HttpMethod.POST, FORGOTTEN_PASSWORD).permitAll()
				.requestMatchers("/api/admin/**").hasRole(Role.ADMIN.name())
				.requestMatchers("/api/teacher/**").hasRole(Role.TEACHER.name())
				.requestMatchers("/api/student/**").hasRole(Role.STUDENT.name())
				.anyRequest().authenticated())
			.formLogin(login -> login.loginProcessingUrl(SESSION)
				.usernameParameter("email")
				.successHandler((request, response, user) -> response.setStatus(HttpStatus.NO_CONTENT.value()))
				.failureHandler((request, response, ex) -> problems.send(request, response, HttpStatus.UNAUTHORIZED,
						"BAD_CREDENTIALS")))
			.logout(logout -> logout.logoutRequestMatcher(paths.matcher(HttpMethod.DELETE, SESSION))
				.logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
			.csrf(CsrfConfigurer::spa)
			.requestCache(RequestCacheConfigurer::disable)
			.exceptionHandling(errors -> errors
				.authenticationEntryPoint((request, response, ex) -> problems.send(request, response,
						HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED"))
				.accessDeniedHandler((request, response, ex) -> problems.send(request, response, HttpStatus.FORBIDDEN,
						ex instanceof CsrfException ? "INVALID_CSRF_TOKEN" : "FORBIDDEN")))
			.addFilterBefore(new AccountSessionFilter(accounts,
					new OrRequestMatcher(paths.matcher(SESSION), paths.matcher(PASSWORD)),
					(request, response) -> problems.send(request, response, HttpStatus.UNAUTHORIZED,
							"UNAUTHENTICATED"),
					(request, response) -> problems.send(request, response, HttpStatus.FORBIDDEN,
							"PASSWORD_CHANGE_REQUIRED")),
					AuthorizationFilter.class)
			.build();
	}

}
