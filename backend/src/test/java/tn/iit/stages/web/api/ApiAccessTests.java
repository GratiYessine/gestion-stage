package tn.iit.stages.web.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static tn.iit.stages.DemoLogin.token;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.DemoApplicationTest;
import tn.iit.stages.DemoLogin;
import tn.iit.stages.DemoRecords;

/**
 * Who can use the REST API. Uses the real login, with its session and its CSRF token,
 * unlike {@link ApiTests}.
 */
@DemoApplicationTest
@Transactional
class ApiAccessTests {

	private static final String NEW_PASSWORD = " une phrase à moi ";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	@ParameterizedTest
	@ValueSource(strings = { "/api/session", "/api/admin/dashboard", "/api/admin/students/1", "/api/teacher/meetings",
			"/api/student/internship", "/api/inconnu" })
	void withoutLoginTheAnswerIsAnErrorAndNotAPage(String url) throws Exception {
		MvcResult result = mockMvc.perform(get(url).accept(MediaType.ALL))
			.andExpect(status().isUnauthorized())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.status").value(401))
			.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"))
			.andExpect(jsonPath("$.detail").value("Connectez-vous pour continuer."))
			.andExpect(jsonPath("$.instance").value(url))
			.andReturn();

		// A session would remember the address, and the login page would then lead to it
		assertThat(result.getRequest().getSession(false)).isNull();
	}

	@ParameterizedTest
	@CsvSource({ DemoLogin.ADMIN + ", ADMIN, /api/admin/dashboard",
			DemoLogin.TEACHER + ", TEACHER, /api/teacher/dashboard",
			DemoLogin.STUDENT + ", STUDENT, /api/student/internship" })
	void eachRoleEntersOnlyItsOwnSpace(String email, String role, String home) throws Exception {
		MockHttpSession session = login(email);

		mockMvc.perform(get("/api/session").session(session))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(4))
			.andExpect(jsonPath("$.email").value(email))
			.andExpect(jsonPath("$.role").value(role))
			.andExpect(jsonPath("$.passwordTemporary").value(false));
		for (String space : new String[] { "/api/admin/dashboard", "/api/teacher/dashboard",
				"/api/student/internship" }) {
			ResultActions result = mockMvc.perform(get(space).session(session));
			if (space.equals(home)) {
				result.andExpect(status().isOk());
			}
			else {
				result.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
			}
		}
	}

	@Test
	void aRoleCannotUseTheActionsOfAnother() throws Exception {
		DemoRecords records = new DemoRecords(jdbc);
		MockHttpSession student = login(DemoLogin.STUDENT);

		for (MockHttpServletRequestBuilder request : new MockHttpServletRequestBuilder[] {
				post(records.fill("/api/admin/internships/{internship}/cancel")),
				post(records.fill("/api/admin/teachers/{teacher}/temporary-password")),
				delete(records.fill("/api/admin/companies/{company}")),
				post(records.fill("/api/teacher/internships/{internship}/steps/{step}/validate")) }) {
			mockMvc.perform(request.session(student).with(token())).andExpect(status().isForbidden());
		}
		assertThat(records.count("internships where status = 'CANCELLED'")).isEqualTo(1);
	}

	@Test
	void pagesAndApiShareTheSession() throws Exception {
		MockHttpSession teacher = login(DemoLogin.TEACHER);

		mockMvc.perform(get("/enseignant").session(teacher))
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
	}

	@ParameterizedTest
	@CsvSource({ DemoLogin.STUDENT + ", mauvais mot de passe", "inconnu@etudiant.test, " + DemoLogin.PASSWORD,
			"omar.jaziri@etudiant.test, !", "'', ''" })
	void refusedLoginNeverSaysWhy(String email, String password) throws Exception {
		tryLogin(email, password).andExpect(status().isUnauthorized())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"))
			.andExpect(jsonPath("$.detail").value("Email ou mot de passe incorrect, ou compte désactivé."));
	}

	/**
	 * What a browser does: read the cookie, send its value in a header, and take the new
	 * cookie given by the login.
	 */
	@Test
	void tokenOfTheCookieAllowsTheActions() throws Exception {
		Cookie first = tokenIn(mockMvc.perform(get("/api/session")).andReturn().getResponse());
		assertThat(first.isHttpOnly()).as("readable by the script").isFalse();

		MvcResult login = mockMvc
			.perform(post("/api/session").cookie(first)
				.header("X-XSRF-TOKEN", first.getValue())
				.param("email", DemoLogin.ADMIN)
				.param("password", DemoLogin.PASSWORD))
			.andExpect(status().isNoContent())
			.andReturn();
		MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
		Cookie second = tokenIn(login.getResponse());
		assertThat(second.getValue()).as("new token after the login").isNotEqualTo(first.getValue());

		String company = "{\"name\": \"Société Neuve\"}";
		mockMvc.perform(json(post("/api/admin/companies"), company).session(session)
			.cookie(second)
			.header("X-XSRF-TOKEN", second.getValue())).andExpect(status().isCreated());
	}

	@Test
	void actionWithoutItsTokenIsRefused() throws Exception {
		MockHttpSession admin = login(DemoLogin.ADMIN);
		String company = "{\"name\": \"Société Forgée\"}";

		// The cookie alone proves nothing: the browser sends it with any request
		Cookie token = tokenIn(mockMvc.perform(get("/api/session").session(admin)).andReturn().getResponse());
		mockMvc.perform(json(post("/api/admin/companies"), company).session(admin).cookie(token))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("INVALID_CSRF_TOKEN"));
		mockMvc.perform(json(post("/api/admin/companies"), company).session(admin)
			.cookie(token)
			.header("X-XSRF-TOKEN", "autre"))
			.andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/session").session(admin)).andExpect(status().isForbidden());
		assertThat(new DemoRecords(jdbc).count("companies where name = 'Société Forgée'")).isZero();
	}

	@Test
	void logoutEndsTheSession() throws Exception {
		MockHttpSession session = login(DemoLogin.ADMIN);

		mockMvc.perform(delete("/api/session").session(session).with(token()))
			.andExpect(status().isNoContent())
			.andExpect(content().string(""));
		assertThat(session.isInvalid()).isTrue();
	}

	@Test
	void forgottenPasswordIsReportedWithoutLoginThenDismissed() throws Exception {
		DemoRecords records = new DemoRecords(jdbc);
		for (String email : new String[] { "omar.jaziri@etudiant.test", "inconnu@etudiant.test" }) {
			change(json(post("/api/password-requests"), "{\"email\": \"" + email + "\"}"))
				.andExpect(status().isNoContent())
				.andExpect(content().string(""));
		}
		change(json(post("/api/password-requests"), "{\"email\": \"omar\"}")).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fields.email").isArray());

		MockHttpSession admin = login(DemoLogin.ADMIN);
		String student = records.id("users where email = 'omar.jaziri@etudiant.test'");
		mockMvc.perform(get("/api/admin/dashboard").session(admin))
			.andExpect(jsonPath("$.passwordRequests.length()").value(1))
			.andExpect(jsonPath("$.passwordRequests[0].name").value("Omar Jaziri"));
		change(delete("/api/admin/password-requests/" + student).session(admin)).andExpect(status().isNoContent());
		mockMvc.perform(get("/api/admin/dashboard").session(admin))
			.andExpect(jsonPath("$.passwordRequests").isEmpty());
	}

	@Test
	void disablingAnAccountEndsItsSession() throws Exception {
		MockHttpSession teacher = login(DemoLogin.TEACHER);

		jdbc.update("update users set enabled = false where email = ?", DemoLogin.TEACHER);

		mockMvc.perform(get("/api/teacher/dashboard").session(teacher))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
		assertThat(teacher.isInvalid()).isTrue();
		// The account read by the first login is still in the shared transaction
		entityManager.clear();
		tryLogin(DemoLogin.TEACHER, DemoLogin.PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void administratorGivesAPasswordThatItsOwnerReplaces() throws Exception {
		String email = "omar.jaziri@etudiant.test";
		String account = "/api/admin/students/" + new DemoRecords(jdbc).id("users where email = '" + email + "'");
		MockHttpSession admin = login(DemoLogin.ADMIN);
		mockMvc.perform(get(account).session(admin)).andExpect(jsonPath("$.passwordState").value("NONE"));

		String answer = change(post(account + "/temporary-password").session(admin)).andExpect(status().isOk())
			.andExpect(header().string("Cache-Control", containsString("no-store")))
			.andReturn()
			.getResponse()
			.getContentAsString();
		String temporary = JsonPath.read(answer, "$.password");
		mockMvc.perform(get(account).session(admin)).andExpect(jsonPath("$.passwordState").value("TEMPORARY"));

		// With this password, nothing else is possible before choosing another one
		MockHttpSession owner = login(email, temporary);
		mockMvc.perform(get("/api/session").session(owner))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.passwordTemporary").value(true));
		mockMvc.perform(get("/api/student/internship").session(owner))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));

		change(newPassword(temporary, NEW_PASSWORD, NEW_PASSWORD).session(owner)).andExpect(status().isNoContent());
		assertThat(owner.isInvalid()).isTrue();

		// The spaces typed around a password belong to it
		tryLogin(email, temporary).andExpect(status().isUnauthorized());
		tryLogin(email, NEW_PASSWORD.strip()).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/session").session(login(email, NEW_PASSWORD)))
			.andExpect(jsonPath("$.passwordTemporary").value(false));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			phrase pour les tests | trop court          | trop court          | newPassword
			phrase pour les tests | une nouvelle phrase | une autre phrase    | confirmationIdentical
			phrase pour les tests | ''                  | ''                  | newPassword
			""")
	void impossiblePasswordIsReportedOnItsField(String current, String chosen, String confirmation, String field)
			throws Exception {
		change(newPassword(current, chosen, confirmation).session(login(DemoLogin.STUDENT)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("INVALID_FIELDS"))
			.andExpect(jsonPath("$.fields." + field).isNotEmpty());
	}

	@Test
	void wrongCurrentPasswordIsRefusedAndKeepsTheSession() throws Exception {
		MockHttpSession student = login(DemoLogin.STUDENT);

		change(newPassword("mauvais mot de passe", "une nouvelle phrase", "une nouvelle phrase").session(student))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("WRONG_PASSWORD"))
			.andExpect(content().string(not(containsString("nouvelle phrase"))));
		assertThat(student.isInvalid()).isFalse();
	}

	@Test
	void pagesKeepTheirOwnAnswers() throws Exception {
		mockMvc.perform(get("/admin")).andExpect(redirectedUrl("/connexion"));
		mockMvc.perform(get("/inconnu").session(login(DemoLogin.ADMIN)))
			.andExpect(status().isNotFound())
			.andExpect(header().doesNotExist("Content-Type"));
	}

	private static MockHttpServletRequestBuilder newPassword(String current, String chosen, String confirmation) {
		return json(put("/api/password"), """
				{"currentPassword": "%s", "newPassword": "%s", "confirmation": "%s"}
				""".formatted(current, chosen, confirmation));
	}

	private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
		return request.contentType(MediaType.APPLICATION_JSON).content(body);
	}

	/**
	 * The last cookie is the one that a browser keeps.
	 */
	private static Cookie tokenIn(MockHttpServletResponse response) {
		Cookie[] cookies = response.getCookies();
		Cookie last = cookies[cookies.length - 1];
		assertThat(last.getName()).isEqualTo("XSRF-TOKEN");
		assertThat(last.getValue()).isNotEmpty();
		return last;
	}

	private MockHttpSession login(String email) throws Exception {
		return login(email, DemoLogin.PASSWORD);
	}

	private MockHttpSession login(String email, String password) throws Exception {
		return (MockHttpSession) tryLogin(email, password).andExpect(status().isNoContent())
			.andReturn()
			.getRequest()
			.getSession(false);
	}

	private ResultActions tryLogin(String email, String password) throws Exception {
		return mockMvc.perform(post("/api/session").with(token()).param("email", email).param("password", password));
	}

	private ResultActions change(MockHttpServletRequestBuilder request) throws Exception {
		ResultActions result = mockMvc.perform(request.with(token()));
		// The test shares the transaction of the application: write its changes and forget them
		entityManager.flush();
		entityManager.clear();
		return result;
	}

}
