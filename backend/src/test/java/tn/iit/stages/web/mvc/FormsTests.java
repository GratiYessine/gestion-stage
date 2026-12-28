package tn.iit.stages.web.mvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import org.hamcrest.FeatureMatcher;
import org.hamcrest.Matcher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;
import tn.iit.stages.TestcontainersConfiguration;

/**
 * Every form and button, from the request to the database, on the demo records. Each test
 * is rolled back. The current teacher is Leïla Mansour and the current student is Yasmine
 * Gharbi (GL-2401).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
@Transactional
class FormsTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entityManager;

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			/admin/etudiants/nouveau                     | Ajouter un étudiant
			/admin/etudiants/{student}                   | yasmine.gharbi@etudiant.test
			/admin/enseignants/nouveau                   | Ajouter un enseignant
			/admin/enseignants/{teacher}                 | Compte actif
			/admin/entreprises/nouveau                   | Ajouter une entreprise
			/admin/entreprises/{company}                 | Personne à contacter
			/admin/stages/nouveau                        | Walid Ayari (RS-2420)
			/admin/stages/{internship}/modifier          | Portail de réservation en ligne
			/enseignant/stages/{internship}/etapes/nouveau       | Ajouter une étape
			/enseignant/stages/{internship}/etapes/{step}        | Développement
			/enseignant/stages/{internship}/reunions/nouveau     | Date et heure
			/enseignant/stages/{internship}/reunions/{meeting}   | Point sur le développement
			/enseignant/stages/{internship}/reunions/{held}/compte-rendu | Conception acceptée.
			/enseignant/stages/{internship}/observations/nouveau | Recommandation
			/etudiant/etapes/{step}                      | Réservation terminée
			/etudiant/livrables/nouveau                  | Lien (facultatif)
			/etudiant/livrables/{deliverable}            | Présenté sur place, sans lien public.
			""")
	void formPageIsRendered(String url, String expected) throws Exception {
		mockMvc.perform(get(fill(url)))
			.andExpect(status().isOk())
			.andExpect(content().string(shows(expected)))
			.andExpect(content().string(not(containsString("??"))));
	}

	@Test
	void administratorAddsAStudent() throws Exception {
		submit("/admin/etudiants/nouveau", "firstName", "  Ali ", "lastName", "Ben Salah", "email",
				"Ali.BenSalah@etudiant.test", "studentNumber", "GL-2499", "program", "Génie logiciel")
			.andExpect(redirectedUrl("/admin/etudiants"))
			.andExpect(flash().attribute("notice", "student.created"));

		assertThat(jdbc.queryForObject("""
				select u.first_name || '/' || u.email || '/' || u.enabled from users u
				join students s on s.id = u.id where s.student_number = 'GL-2499'
				""", String.class)).isEqualTo("Ali/ali.bensalah@etudiant.test/true");
	}

	@Test
	void invalidFormIsShownAgainWithTheReasons() throws Exception {
		submit("/admin/etudiants/nouveau", "firstName", " ", "lastName", "Ben Salah", "email", "pas-un-email",
				"studentNumber", "x".repeat(31), "program", "Génie logiciel")
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("Ce champ est obligatoire.")))
			.andExpect(content().string(containsString("Saisissez une adresse email valide.")))
			.andExpect(content().string(containsString("Ce texte est trop long : 30 caractères au maximum.")))
			.andExpect(content().string(containsString("value=\"Ben Salah\"")))
			.andExpect(content().string(containsString("aria-invalid=\"true\"")));
	}

	@Test
	void refusedFormExplainsTheRule() throws Exception {
		submit("/admin/enseignants/nouveau", "firstName", "Leïla", "lastName", "Autre", "email",
				"leila.mansour@iit.test", "department", "Génie logiciel")
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("déjà utilisée par un autre compte")))
			.andExpect(content().string(containsString("value=\"Autre\"")));
	}

	@Test
	void administratorEditsAndDisablesATeacher() throws Exception {
		submit("/admin/enseignants/{teacher}", "firstName", "Leïla", "lastName", "Mansour", "email",
				"leila.mansour@iit.test", "department", "Informatique")
			.andExpect(redirectedUrl("/admin/enseignants"));

		assertThat(count("teachers t join users u on u.id = t.id where t.department = 'Informatique' and not u.enabled"))
			.isEqualTo(1);
	}

	@Test
	void linkedCompanyIsNotDeletedAndUnlinkedOneIs() throws Exception {
		submit("/admin/entreprises/{company}/suppression").andExpect(redirectedUrl("/admin/entreprises"))
			.andExpect(flash().attribute("problem", "rule.COMPANY_LINKED"));

		submit("/admin/entreprises/nouveau", "name", "Société Neuve", "sector", "", "contactEmail", "")
			.andExpect(redirectedUrl("/admin/entreprises"));
		assertThat(count("companies where name = 'Société Neuve' and sector is null and contact_email is null"))
			.isEqualTo(1);
		submit("/admin/entreprises/" + id("companies where name = 'Société Neuve'") + "/suppression")
			.andExpect(flash().attribute("notice", "company.deleted"));
		assertThat(count("companies where name = 'Société Neuve'")).isZero();
	}

	@Test
	void administratorCreatesAnInternship() throws Exception {
		String student = id("students where student_number = 'RS-2420'");
		String company = id("companies where name = 'Solenvie Énergie'");
		submit("/admin/stages/nouveau", "studentId", student, "companyId", company, "supervisorId", "", "title",
				"Sauvegarde des sites", "startDate", "2027-03-10", "endDate", "2027-03-01")
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("La date de fin doit être après la date de début.")))
			.andExpect(content().string(containsString("value=\"2027-03-10\"")));

		submit("/admin/stages/nouveau", "studentId", student, "companyId", company, "supervisorId", "", "title",
				"Sauvegarde des sites", "startDate", "2027-03-01", "endDate", "2027-06-30")
			.andExpect(redirectedUrl("/admin/stages"));
		assertThat(count("internships where title = 'Sauvegarde des sites' and status = 'PLANNED' "
				+ "and supervisor_id is null and start_date = '2027-03-01'"))
			.isEqualTo(1);
	}

	@Test
	void administratorAssignsASupervisorThenStarts() throws Exception {
		String unsupervised = "/admin/stages/"
				+ id("internships where title = 'Optimisation des tournées de livraison'");
		mockMvc.perform(get(unsupervised))
			.andExpect(content().string(containsString("Affecter un enseignant")))
			.andExpect(content().string(not(containsString("Démarrer le stage"))));
		submit(unsupervised + "/demarrage").andExpect(flash().attribute("problem", "rule.SUPERVISOR_REQUIRED"));

		submit(unsupervised + "/encadrant", "supervisorId", fill("{teacher}")).andExpect(redirectedUrl(unsupervised));
		mockMvc.perform(get(unsupervised)).andExpect(content().string(containsString("Démarrer le stage")));
		submit(unsupervised + "/demarrage").andExpect(flash().attribute("notice", "internship.started"));
		// Started, but no step is defined yet
		mockMvc.perform(get(unsupervised)).andExpect(content().string(not(containsString("Terminer le stage"))));
		assertThat(count("internships where title = 'Optimisation des tournées de livraison' and status = 'IN_PROGRESS'"))
			.isEqualTo(1);
	}

	@Test
	void closedInternshipOffersNoAction() throws Exception {
		submit("/admin/stages/{internship}/cloture").andExpect(flash().attribute("problem", "rule.STEPS_NOT_VALIDATED"));
		submit("/admin/stages/{internship}/annulation")
			.andExpect(flash().attribute("notice", "internship.cancelled"));

		for (String url : new String[] { "/admin/stages/{internship}", "/enseignant/stages/{internship}",
				"/enseignant/stages/{internship}?onglet=reunions", "/etudiant", "/etudiant?onglet=livrables" }) {
			mockMvc.perform(get(fill(url)))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("class=\"button"))));
		}
		mockMvc.perform(get(fill("/admin/stages/{internship}/modifier")))
			.andExpect(status().isConflict())
			.andExpect(content().string(containsString("Ce stage est terminé ou annulé.")));
	}

	@Test
	void teacherManagesSteps() throws Exception {
		String steps = "/enseignant/stages/{internship}/etapes/";
		submit(steps + "nouveau", "title", "Soutenance", "dueDate", "2027-03-15")
			.andExpect(redirectedUrl(fill("/enseignant/stages/{internship}")));
		String created = id("progress_steps where title = 'Soutenance' and position = 6");
		submit(steps + created, "title", "Soutenance finale", "dueDate", "").andExpect(status().isFound());
		assertThat(count("progress_steps where title = 'Soutenance finale' and due_date is null")).isEqualTo(1);
		submit(steps + created + "/suppression").andExpect(flash().attribute("notice", "step.deleted"));
		submit(steps + "{step}/suppression").andExpect(flash().attribute("problem", "rule.STEP_ALREADY_BEGUN"));

		submit(steps + "{step}/validation").andExpect(flash().attribute("problem", "rule.STEP_NOT_COMPLETE"));
		submit("/etudiant/etapes/{step}", "completionPercent", "100", "comment", "Terminé")
			.andExpect(redirectedUrl("/etudiant"));
		submit(steps + "{step}/validation").andExpect(flash().attribute("notice", "step.validated"));
		assertThat(count("progress_steps where title = 'Développement' and progress_comment = 'Terminé' "
				+ "and validated_at is not null"))
			.isEqualTo(1);
	}

	@Test
	void teacherManagesMeetingsAndRemarks() throws Exception {
		String meetings = "/enseignant/stages/{internship}/reunions/";
		String target = fill("/enseignant/stages/{internship}?onglet=reunions");
		submit(meetings + "nouveau", "scheduledAt", "2020-01-06T10:30", "location", "Salle A", "agenda", "Rattrapage")
			.andExpect(redirectedUrl(target));
		String created = id("meetings where agenda = 'Rattrapage' and scheduled_at = '2020-01-06 10:30'");
		mockMvc.perform(get(target)).andExpect(content().string(containsString("Écrire le compte rendu")));
		submit(meetings + created + "/compte-rendu", "summary", "Point fait").andExpect(redirectedUrl(target));
		assertThat(count("meetings where agenda = 'Rattrapage' and status = 'HELD' and summary = 'Point fait'"))
			.isEqualTo(1);

		submit(meetings + "{meeting}/compte-rendu", "summary", "Trop tôt").andExpect(status().isOk())
			.andExpect(content().string(containsString("écrit après la réunion.")));
		submit(meetings + "{meeting}/annulation").andExpect(flash().attribute("notice", "meeting.cancelled"));

		submit("/enseignant/stages/{internship}/observations/nouveau", "type", "RECOMMENDATION", "content",
				"<script>alert(1)</script>")
			.andExpect(status().isFound());
		mockMvc.perform(get(fill("/etudiant?onglet=observations")))
			.andExpect(content().string(containsString("&lt;script&gt;alert(1)&lt;/script&gt;")))
			.andExpect(content().string(not(containsString("<script>alert(1)"))));
	}

	@Test
	void teacherCannotChangeAnInternshipOfSomeoneElse() throws Exception {
		String other = "/enseignant/stages/" + id("internships where title = 'Prévision de l''occupation des lits'");
		mockMvc.perform(get(other + "/etapes/nouveau")).andExpect(status().isNotFound());
		submit(other + "/etapes/nouveau", "title", "Intrusion").andExpect(status().isNotFound());
		submit(other + "/observations/nouveau", "type", "OBSERVATION", "content", "Intrusion")
			.andExpect(status().isNotFound());
		assertThat(count("progress_steps where title = 'Intrusion'")).isZero();
		assertThat(count("observations where content = 'Intrusion'")).isZero();
	}

	@ParameterizedTest
	@CsvSource({ "101, Saisissez un nombre entre 0 et 100.", "-1, Saisissez un nombre entre 0 et 100.",
			"beaucoup, Saisissez un nombre entier.", "'', Ce champ est obligatoire." })
	void impossibleProgressIsRejected(String percent, String reason) throws Exception {
		submit("/etudiant/etapes/{step}", "completionPercent", percent, "comment", "Texte gardé")
			.andExpect(status().isOk())
			.andExpect(content().string(containsString(reason)))
			.andExpect(content().string(shows("Texte gardé")));
	}

	@Test
	void studentSubmitsOnlyWebLinks() throws Exception {
		submit("/etudiant/livrables/nouveau", "title", "Rapport", "url", "javascript:alert(1)")
			.andExpect(status().isOk())
			.andExpect(content().string(containsString("Le lien doit commencer par http:// ou https://")));

		submit("/etudiant/livrables/nouveau", "title", "Rapport", "url", "https://exemple.test/rapport")
			.andExpect(redirectedUrl("/etudiant?onglet=livrables"));
		assertThat(count("deliverables where title = 'Rapport' and url = 'https://exemple.test/rapport'")).isEqualTo(1);
	}

	@Test
	void studentCannotChangeTheWorkOfSomeoneElse() throws Exception {
		String step = id("progress_steps where title = 'Modèle de référence'");
		mockMvc.perform(get("/etudiant/etapes/" + step)).andExpect(status().isNotFound());
		submit("/etudiant/etapes/" + step, "completionPercent", "100").andExpect(status().isNotFound());
		submit("/etudiant/livrables/" + id("deliverables where title = 'Description des données'"), "title", "X")
			.andExpect(status().isNotFound());
	}

	@Test
	void resultOfAnActionIsShownOnTheNextPage() throws Exception {
		mockMvc.perform(get("/admin/etudiants").flashAttr("notice", "student.created"))
			.andExpect(content().string(containsString("Étudiant ajouté.")));
		mockMvc.perform(get("/admin/etudiants").flashAttr("problem", "rule.STUDENT_LINKED"))
			.andExpect(content().string(containsString("Vous pouvez désactiver son compte.")));
	}

	/**
	 * Form fields contain HTML entities (&eacute;): compare the text that a browser displays.
	 */
	private static Matcher<String> shows(String text) {
		return new FeatureMatcher<>(containsString(text), "displayed text", "displayed text") {

			@Override
			protected String featureValueOf(String html) {
				return HtmlUtils.htmlUnescape(html);
			}

		};
	}

	private ResultActions submit(String url, String... fields) throws Exception {
		var request = post(fill(url));
		for (int i = 0; i < fields.length; i += 2) {
			request.param(fields[i], fields[i + 1]);
		}
		ResultActions result = mockMvc.perform(request);
		// The test shares the transaction of the application: write its changes and forget them
		entityManager.flush();
		entityManager.clear();
		return result;
	}

	private String fill(String url) {
		return url.replace("{internship}", id("internships where title = 'Portail de réservation en ligne'"))
			.replace("{student}", id("users where email = 'yasmine.gharbi@etudiant.test'"))
			.replace("{teacher}", id("users where email = 'leila.mansour@iit.test'"))
			.replace("{company}", id("companies where name = 'Atelier Numérix'"))
			.replace("{step}",
					id("progress_steps where title = 'Développement' and completion_percent in (60, 100)"))
			.replace("{meeting}", id("meetings where agenda = 'Point sur le développement'"))
			.replace("{held}", id("meetings where agenda = 'Revue de la conception'"))
			.replace("{deliverable}", id("deliverables where title = 'Prototype'"));
	}

	private String id(String from) {
		return jdbc.queryForObject("select id from " + from, String.class);
	}

	private int count(String from) {
		return jdbc.queryForObject("select count(*) from " + from, Integer.class);
	}

}
