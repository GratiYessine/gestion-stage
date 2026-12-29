package tn.iit.stages.web.mvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import tn.iit.stages.DemoApplicationTest;
import tn.iit.stages.DemoLogin;
import tn.iit.stages.DemoRecords;

/**
 * Renders every page with the demo records, from the database to the HTML.
 */
@DemoApplicationTest
class PagesTests {

	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private ApplicationRunner demoDataLoader;

	@BeforeEach
	void logIn(@Autowired WebApplicationContext context) {
		mockMvc = DemoLogin.loggedInEverySpace(context);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			/mot-de-passe                       | Changer de mot de passe
			/admin                              | Stages par filière
			/admin/stages                       | Tous les stages
			/admin/stages?q=numérix             | Portail de réservation en ligne
			/admin/stages?q=&status=&supervisorId= | Tous les stages
			/admin/stages?status=CANCELLED      | Migration de la messagerie interne
			/admin/stages?unsupervised=true     | Non affecté
			/admin/stages?q=introuvable         | Aucun stage ne correspond à ces filtres.
			/admin/etudiants                    | Aucun stage actuel
			/admin/enseignants                  | Science des données
			/admin/entreprises                  | Clinique des Oliviers
			/enseignant                         | Prochaines réunions
			/enseignant/etudiants               | Refonte de la prise de rendez-vous
			/enseignant/reunions                | Réunion de démarrage
			/etudiant                           | Étapes validées : 2 sur 5
			/etudiant?onglet=reunions           | Conception acceptée.
			/etudiant?onglet=observations       | Recommandation
			/etudiant?onglet=livrables          | Dossier de conception
			/etudiant?onglet=inconnu            | Cahier des charges
			""")
	void pageShowsItsContent(String url, String expected) throws Exception {
		mockMvc.perform(get(url))
			.andExpect(status().isOk())
			.andExpect(content().string(containsString(expected)))
			.andExpect(content().string(not(containsString("??"))));
	}

	/**
	 * Labels expected: five steps and the internship; eight internships; five meetings; four
	 * internships in progress and two blocking points.
	 */
	@ParameterizedTest
	@CsvSource({ "/etudiant, 6", "/admin/stages, 8", "/enseignant/reunions, 5", "/admin, 6" })
	void eachItemShowsOnlyItsOwnStatus(String url, int expected) throws Exception {
		assertThat(html(url).split("class=\"status[ \"]", -1)).hasSize(expected + 1);
	}

	/**
	 * The menu of the student already has these sections, unlike the two others.
	 */
	@Test
	void sectionsOfAnInternshipAreListedOnce() throws Exception {
		String tabs = "aria-label=\"Sections du stage\"";
		String internship = new DemoRecords(jdbc).id("internships where title = 'Portail de réservation en ligne'");

		mockMvc.perform(get("/etudiant"))
			.andExpect(content().string(not(containsString(tabs))))
			.andExpect(content().string(containsString("/etudiant?onglet=livrables")));
		for (String url : new String[] { "/enseignant/stages/", "/admin/stages/" }) {
			mockMvc.perform(get(url + internship)).andExpect(content().string(containsString(tabs)));
		}
	}

	@Test
	void studentWithoutLateStepSeesNoWarning() throws Exception {
		assertThat(html("/etudiant")).doesNotContain("En retard", "À valider");
	}

	@Test
	void emptyResultShowsNoTable() throws Exception {
		assertThat(html("/admin/stages?q=introuvable")).doesNotContain("<table");
	}

	@Test
	void administratorOpensAnyInternshipButTeacherOnlyTheirOwn() throws Exception {
		Long other = internshipOf("SD-2403");

		mockMvc.perform(get("/admin/stages/{id}", other)).andExpect(status().isOk());
		mockMvc.perform(get("/enseignant/stages/{id}", internshipOf("GL-2401"))).andExpect(status().isOk());
		mockMvc.perform(get("/enseignant/stages/{id}", other))
			.andExpect(status().isNotFound())
			.andExpect(content().string(containsString("Page introuvable")));
	}

	@Test
	void unknownInternshipShowsTheErrorPage() throws Exception {
		mockMvc.perform(get("/admin/stages/999999"))
			.andExpect(status().isNotFound())
			.andExpect(content().string(containsString("Page introuvable")));
	}

	@Test
	void demoRecordsAreNeverAddedTwice() throws Exception {
		Long before = jdbc.queryForObject("select count(*) from users", Long.class);

		demoDataLoader.run(new DefaultApplicationArguments());

		assertThat(before).isEqualTo(12);
		assertThat(jdbc.queryForObject("select count(*) from users", Long.class)).isEqualTo(before);
	}

	@Test
	void unknownStatusIsRejected() throws Exception {
		mockMvc.perform(get("/admin/stages").param("status", "FAUX")).andExpect(status().isBadRequest());
	}

	private String html(String url) throws Exception {
		return mockMvc.perform(get(url)).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
	}

	private Long internshipOf(String studentNumber) {
		return jdbc.queryForObject("""
				select i.id from internships i join students s on s.id = i.student_id where s.student_number = ?
				""", Long.class, studentNumber);
	}

}
