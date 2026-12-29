package tn.iit.stages;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.iit.stages.service.AccountService;

/**
 * Demo accounts, one per role. The password exists only in the temporary test database.
 */
public final class DemoLogin {

	public static final String PASSWORD = "phrase pour les tests";

	public static final String ADMIN = "nadia.ferchichi@iit.test";

	public static final String TEACHER = "leila.mansour@iit.test";

	public static final String STUDENT = "yessine.grati@etudiant.test";

	private DemoLogin() {
	}

	/**
	 * For tests about pages or the API rather than access: each request is sent by the demo
	 * account of the space it asks for.
	 */
	public static MockMvc loggedInEverySpace(WebApplicationContext context) {
		RequestPostProcessor owner = request -> user(context.getBean(AccountService.class)
			.loadUserByUsername(ownerOf(request.getRequestURI()))).postProcessRequest(request);
		return MockMvcBuilders.webAppContextSetup(context)
			.<DefaultMockMvcBuilder>apply(springSecurity())
			.defaultRequest(get("/").with(owner).with(token()))
			.build();
	}

	/**
	 * The CSRF token that each request needs. Not csrf() for the API: it would replace the
	 * cookie of the API with a token in the session, for all the tests.
	 */
	public static RequestPostProcessor token() {
		return request -> {
			if (!request.getRequestURI().startsWith("/api/")) {
				return csrf().postProcessRequest(request);
			}
			request.setCookies(new Cookie("XSRF-TOKEN", "jeton"));
			request.addHeader("X-XSRF-TOKEN", "jeton");
			return request;
		};
	}

	private static String ownerOf(String path) {
		if (path.startsWith("/enseignant") || path.startsWith("/api/teacher")) {
			return TEACHER;
		}
		return path.startsWith("/etudiant") || path.startsWith("/api/student") ? STUDENT : ADMIN;
	}

}
