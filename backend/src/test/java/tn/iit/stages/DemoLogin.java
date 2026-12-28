package tn.iit.stages;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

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

	public static final String STUDENT = "yasmine.gharbi@etudiant.test";

	private DemoLogin() {
	}

	/**
	 * For tests about pages rather than access: each request is sent by the demo account
	 * of the space it asks for.
	 */
	public static MockMvc loggedInEverySpace(WebApplicationContext context) {
		RequestPostProcessor owner = request -> user(context.getBean(AccountService.class)
			.loadUserByUsername(ownerOf(request.getRequestURI()))).postProcessRequest(request);
		return MockMvcBuilders.webAppContextSetup(context)
			.<DefaultMockMvcBuilder>apply(springSecurity())
			.defaultRequest(get("/").with(owner).with(csrf()))
			.build();
	}

	private static String ownerOf(String path) {
		if (path.startsWith("/enseignant")) {
			return TEACHER;
		}
		return path.startsWith("/etudiant") ? STUDENT : ADMIN;
	}

}
