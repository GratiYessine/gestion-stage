package tn.iit.stages.web.mvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.availability.AvailabilityChangeEvent;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.boot.servlet.autoconfigure.MultipartProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.DemoApplicationTest;
import tn.iit.stages.DemoLogin;
import tn.iit.stages.domain.FileFormat;
import tn.iit.stages.dto.CurrentUser;

/**
 * Who can enter, where each role can go and when a session ends. Uses the real login page
 * and its session, unlike the tests of the pages.
 */
@DemoApplicationTest
@Transactional
class AccessTests {

	private static final String NEW_PASSWORD = " une phrase à moi ";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ApplicationContext application;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	@ParameterizedTest
	@ValueSource(strings = { "/", "/admin", "/admin/stages/1", "/admin/etudiants/nouveau", "/enseignant",
			"/enseignant/stages/1", "/etudiant", "/etudiant/livrables/nouveau", "/mot-de-passe", "/inconnu",
			"/actuator", "/actuator/env" })
	void withoutLoginEveryPageLeadsToTheLoginPage(String url) throws Exception {
		mockMvc.perform(get(url)).andExpect(status().isFound()).andExpect(redirectedUrl("/connexion"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "/connexion", "/mot-de-passe-oublie", "/css/app.css", "/js/app.js", "/icons.svg",
			"/favicon.svg", "/actuator/health" })
	void onlyTheLoginPagesAndTheirFilesArePublic(String url) throws Exception {
		mockMvc.perform(get(url)).andExpect(status().isOk());
	}

	@Test
	void theServerIsNotHealthyBeforeItsAccountsAreLoaded() throws Exception {
		AvailabilityChangeEvent.publish(application, ReadinessState.REFUSING_TRAFFIC);
		try {
			mockMvc.perform(get("/actuator/health")).andExpect(status().isServiceUnavailable());
		}
		finally {
			AvailabilityChangeEvent.publish(application, ReadinessState.ACCEPTING_TRAFFIC);
		}
	}

	@ParameterizedTest
	@CsvSource({ DemoLogin.ADMIN + ", /admin", DemoLogin.TEACHER + ", /enseignant", DemoLogin.STUDENT + ", /etudiant" })
	void eachRoleEntersOnlyItsOwnSpace(String email, String home) throws Exception {
		MockHttpSession session = login(email);

		mockMvc.perform(get("/").session(session)).andExpect(redirectedUrl(home));
		mockMvc.perform(get("/connexion").session(session)).andExpect(redirectedUrl("/"));
		for (String space : new String[] { "/admin", "/enseignant", "/etudiant" }) {
			mockMvc.perform(get(space).session(session))
				.andExpect(space.equals(home) ? status().isOk() : status().isForbidden());
		}
	}

	@Test
	void aRoleCannotUseTheFormsOfAnother() throws Exception {
		MockHttpSession student = login(DemoLogin.STUDENT);
		String internship = id("internships where title = 'Portail de réservation en ligne'");
		String step = id("progress_steps where title = 'Développement' and completion_percent = 60");

		for (String url : new String[] { "/admin/etudiants/nouveau", "/admin/stages/" + internship + "/annulation",
				"/admin/etudiants/" + id("users where email = 'omar.jaziri@etudiant.test'") + "/mot-de-passe",
				"/enseignant/stages/" + internship + "/etapes/" + step + "/validation" }) {
			mockMvc.perform(post(url).session(student).with(csrf())).andExpect(status().isForbidden());
		}
		assertThat(count("internships where status = 'CANCELLED'")).isEqualTo(1);
	}

	@ParameterizedTest
	@CsvSource({ DemoLogin.STUDENT + ", mauvais mot de passe", "inconnu@etudiant.test, " + DemoLogin.PASSWORD,
			"omar.jaziri@etudiant.test, !", "'', ''" })
	void refusedLoginNeverSaysWhy(String email, String password) throws Exception {
		tryLogin(email, password).andExpect(redirectedUrl("/connexion?erreur")).andExpect(unauthenticated());
	}

	@Test
	void disabledAccountIsRefusedLikeAWrongPassword() throws Exception {
		jdbc.update("update users set enabled = false where email = ?", DemoLogin.STUDENT);

		tryLogin(DemoLogin.STUDENT, DemoLogin.PASSWORD).andExpect(redirectedUrl("/connexion?erreur"))
			.andExpect(unauthenticated());
	}

	@Test
	void forgottenPasswordIsReportedFromTheLoginPage() throws Exception {
		mockMvc.perform(get("/connexion"))
			.andExpect(content().string(containsString("<a href=\"/mot-de-passe-oublie\">Mot de passe oublié ?</a>")));
		mockMvc.perform(post("/mot-de-passe-oublie").with(csrf()).param("email", "omar.jaziri@etudiant.test"))
			.andExpect(redirectedUrl("/mot-de-passe-oublie?envoyee"));
		entityManager.flush();

		String student = id("users where email = 'omar.jaziri@etudiant.test'");
		mockMvc.perform(get("/admin").session(login(DemoLogin.ADMIN)))
			.andExpect(content().string(containsString("Mots de passe oubliés")))
			.andExpect(content().string(containsString("/admin/etudiants/" + student + "#mot-de-passe")));
	}

	@Test
	void requestNeverSaysWhetherTheEmailHasAnAccount() throws Exception {
		for (String email : new String[] { DemoLogin.STUDENT, DemoLogin.ADMIN, "inconnu@etudiant.test" }) {
			mockMvc.perform(post("/mot-de-passe-oublie").with(csrf()).param("email", email))
				.andExpect(redirectedUrl("/mot-de-passe-oublie?envoyee"));
		}
		entityManager.flush();
		assertThat(count("users where password_requested_at is not null")).isEqualTo(1);
	}

	@Test
	void requestNeedsAnEmailAndNoSession() throws Exception {
		mockMvc.perform(post("/mot-de-passe-oublie").with(csrf()).param("email", "omar"))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("email-error")));
		mockMvc.perform(get("/mot-de-passe-oublie").session(login(DemoLogin.STUDENT)))
			.andExpect(redirectedUrl("/"));
	}

	@Test
	void emailIsAcceptedInAnyCase() throws Exception {
		tryLogin("Yessine.Grati@Etudiant.TEST", DemoLogin.PASSWORD).andExpect(redirectedUrl("/"));
	}

	@Test
	void loginLeadsBackToTheRequestedPage() throws Exception {
		MockHttpSession session = (MockHttpSession) mockMvc.perform(get("/enseignant/reunions"))
			.andReturn()
			.getRequest()
			.getSession();
		String before = session.getId();

		String target = mockMvc
			.perform(post("/connexion").session(session).with(request -> {
				// Sent by the browser with its cookie
				request.setRequestedSessionId(before);
				return request;
			})
				.with(csrf())
				.param("email", DemoLogin.TEACHER)
				.param("password", DemoLogin.PASSWORD))
			.andReturn()
			.getResponse()
			.getRedirectedUrl();

		assertThat(target).contains("/enseignant/reunions");
		assertThat(session.getId()).as("new identifier after the login").isNotEqualTo(before);
	}

	@Test
	void sessionDoesNotKeepThePasswordHash() throws Exception {
		SecurityContext context = (SecurityContext) login(DemoLogin.ADMIN)
			.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);

		assertThat(((CurrentUser) context.getAuthentication().getPrincipal()).getPassword()).isNull();
	}

	@Test
	void logoutEndsTheSession() throws Exception {
		MockHttpSession session = login(DemoLogin.ADMIN);

		// A link cannot log someone out, only the button
		mockMvc.perform(get("/deconnexion").session(session)).andExpect(status().isNotFound());
		mockMvc.perform(post("/deconnexion").session(session).with(csrf()))
			.andExpect(redirectedUrl("/connexion?deconnexion"));
		assertThat(session.isInvalid()).isTrue();
	}

	@Test
	void formWithoutItsTokenIsRefused() throws Exception {
		MockHttpSession admin = login(DemoLogin.ADMIN);

		mockMvc.perform(post("/admin/entreprises/nouveau").session(admin).param("name", "Société Forgée"))
			.andExpect(status().isForbidden());
		mockMvc.perform(post("/admin/entreprises/nouveau").session(admin)
			.param("name", "Société Forgée")
			.with(csrf().useInvalidToken())).andExpect(status().isForbidden());
		assertThat(count("companies where name = 'Société Forgée'")).isZero();

		// After the end of the session, the person only has to log in again
		mockMvc.perform(post("/admin/entreprises/nouveau")).andExpect(redirectedUrl("/connexion?fin"));
	}

	/**
	 * The server gives up reading such a form, so it finds neither the token nor the fields.
	 */
	@Test
	void fileThatIsTooLargeIsNotMistakenForAForgedForm(@Autowired MultipartProperties limits) throws Exception {
		assertThat(limits.getMaxFileSize().toBytes()).isEqualTo(FileFormat.MAX_SIZE);
		byte[] body = new byte[FileFormat.MAX_SIZE + 1];

		mockMvc.perform(post("/etudiant/livrables/nouveau").session(login(DemoLogin.STUDENT))
			.contentType("multipart/form-data; boundary=x")
			.content(body)).andExpect(status().is(413));
		mockMvc.perform(post("/etudiant/livrables/nouveau").contentType("multipart/form-data; boundary=x")
			.content(body)).andExpect(redirectedUrl("/connexion?fin"));
	}

	@Test
	void tokenOfThePageMakesItsFormWork() throws Exception {
		MockHttpSession admin = login(DemoLogin.ADMIN);
		String html = html("/admin/entreprises/nouveau", admin);

		mockMvc.perform(post("/admin/entreprises/nouveau").session(admin)
			.param("name", "Société Neuve")
			.param("_csrf", first("name=\"_csrf\" value=\"([^\"]+)\"", html)))
			.andExpect(redirectedUrl("/admin/entreprises"));
	}

	@Test
	void tokenNeverGoesIntoAnAddress() throws Exception {
		String filters = first("(?s)(<form class=\"filters\".*?</form>)", html("/admin/stages", login(DemoLogin.ADMIN)));

		assertThat(filters).contains("method=\"get\"").doesNotContain("_csrf");
	}

	@Test
	void browserIsToldToProtectThePages() throws Exception {
		mockMvc.perform(get("/connexion"))
			.andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")))
			.andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
			.andExpect(header().string("X-Content-Type-Options", "nosniff"))
			.andExpect(header().string("Referrer-Policy", "same-origin"))
			.andExpect(header().string("Cache-Control", containsString("no-store")));
	}

	@Test
	void disablingAnAccountEndsItsSession() throws Exception {
		MockHttpSession teacher = login(DemoLogin.TEACHER);
		mockMvc.perform(get("/enseignant").session(teacher)).andExpect(status().isOk());

		jdbc.update("update users set enabled = false where email = ?", DemoLogin.TEACHER);

		mockMvc.perform(get("/enseignant").session(teacher)).andExpect(redirectedUrl("/connexion?fin"));
		assertThat(teacher.isInvalid()).isTrue();
	}

	@Test
	void administratorGivesAPasswordThatItsOwnerReplaces() throws Exception {
		String email = "omar.jaziri@etudiant.test";
		String page = "/admin/etudiants/" + id("users where email = '" + email + "'");
		MockHttpSession admin = login(DemoLogin.ADMIN);
		assertThat(html(page, admin)).contains("Ce compte n&#39;a pas de mot de passe.");

		MvcResult reset = change(post(page + "/mot-de-passe").session(admin)).andExpect(redirectedUrl(page))
			.andReturn();
		String temporary = (String) reset.getFlashMap().get("temporaryPassword");
		assertThat(html(page, admin)).contains(temporary);
		assertThat(html(page, admin)).doesNotContain(temporary).contains("pas encore été remplacé");

		// With this password, nothing else is possible before choosing another one
		MockHttpSession owner = login(email, temporary);
		mockMvc.perform(get("/etudiant").session(owner)).andExpect(redirectedUrl("/mot-de-passe"));
		change(post("/etudiant/livrables/nouveau").session(owner).param("title", "Rapport"))
			.andExpect(redirectedUrl("/mot-de-passe"));
		mockMvc.perform(get("/css/app.css").session(owner)).andExpect(status().isOk());
		assertThat(html("/mot-de-passe", owner)).contains("Choisissez votre mot de passe", "Se déconnecter")
			.doesNotContain("href=\"/etudiant\"");

		MockHttpSession otherDevice = login(email, temporary);
		change(newPassword(temporary, NEW_PASSWORD, NEW_PASSWORD).session(owner))
			.andExpect(redirectedUrl("/connexion?modifie"));
		assertThat(owner.isInvalid()).isTrue();
		mockMvc.perform(get("/mot-de-passe").session(otherDevice)).andExpect(redirectedUrl("/connexion?fin"));

		tryLogin(email, temporary).andExpect(redirectedUrl("/connexion?erreur"));
		tryLogin(email, NEW_PASSWORD.strip()).andExpect(redirectedUrl("/connexion?erreur"));
		mockMvc.perform(get("/").session(login(email, NEW_PASSWORD))).andExpect(redirectedUrl("/etudiant"));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			mauvais mot de passe  | une nouvelle phrase | une nouvelle phrase | Le mot de passe actuel est incorrect.
			phrase pour les tests | phrase pour les tests | phrase pour les tests | différent de l&#39;actuel.
			phrase pour les tests | trop court          | trop court          | au moins 12 caractères.
			phrase pour les tests | une nouvelle phrase | une autre phrase    | mots de passe sont différents.
			phrase pour les tests | ''                  | ''                  | Ce champ est obligatoire.
			""")
	void impossiblePasswordIsRefusedAndNeverSentBack(String current, String chosen, String confirmation, String reason)
			throws Exception {
		MockHttpSession student = login(DemoLogin.STUDENT);

		change(newPassword(current, chosen, confirmation).session(student)).andExpect(status().isOk())
			.andExpect(content().string(containsString(reason)))
			.andExpect(content().string(not(containsString("value=\"" + current))))
			.andExpect(content().string(not(containsString("nouvelle phrase"))));
		tryLogin(DemoLogin.STUDENT, DemoLogin.PASSWORD).andExpect(redirectedUrl("/"));
	}

	@Test
	void passwordLongerThanBCryptReadsIsRefused() throws Exception {
		String tooLong = "é".repeat(37);

		change(newPassword(DemoLogin.PASSWORD, tooLong, tooLong).session(login(DemoLogin.STUDENT)))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("Ce mot de passe est trop long.")));
	}

	@ParameterizedTest
	@CsvSource({ "erreur, Email ou mot de passe incorrect", "fin, Votre session est terminée.",
			"modifie, Mot de passe modifié.", "deconnexion, Vous êtes déconnecté." })
	void loginPageExplainsWhyItIsShown(String reason, String expected) throws Exception {
		mockMvc.perform(get("/connexion").queryParam(reason, ""))
			.andExpect(content().string(containsString(expected)));
		mockMvc.perform(get("/connexion")).andExpect(content().string(not(containsString("class=\"notice"))));
	}

	private static MockHttpServletRequestBuilder newPassword(String current, String chosen, String confirmation) {
		return post("/mot-de-passe").param("currentPassword", current)
			.param("newPassword", chosen)
			.param("confirmation", confirmation);
	}

	private MockHttpSession login(String email) throws Exception {
		return login(email, DemoLogin.PASSWORD);
	}

	private MockHttpSession login(String email, String password) throws Exception {
		return (MockHttpSession) tryLogin(email, password).andExpect(redirectedUrl("/"))
			.andReturn()
			.getRequest()
			.getSession(false);
	}

	private ResultActions tryLogin(String email, String password) throws Exception {
		return mockMvc.perform(formLogin("/connexion").userParameter("email").user(email).password(password));
	}

	private ResultActions change(MockHttpServletRequestBuilder request) throws Exception {
		ResultActions result = mockMvc.perform(request.with(csrf()));
		// The test shares the transaction of the application: write its changes and forget them
		entityManager.flush();
		entityManager.clear();
		return result;
	}

	private String html(String url, MockHttpSession session) throws Exception {
		return mockMvc.perform(get(url).session(session))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString(StandardCharsets.UTF_8);
	}

	private static String first(String regex, String text) {
		Matcher matcher = Pattern.compile(regex).matcher(text);
		assertThat(matcher.find()).as(regex).isTrue();
		return matcher.group(1);
	}

	private String id(String from) {
		return jdbc.queryForObject("select id from " + from, String.class);
	}

	private int count(String from) {
		return jdbc.queryForObject("select count(*) from " + from, Integer.class);
	}

}
