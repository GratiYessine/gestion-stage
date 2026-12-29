package tn.iit.stages.web.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tn.iit.stages.DemoApplicationTest;
import tn.iit.stages.DemoLogin;
import tn.iit.stages.DemoRecords;
import tn.iit.stages.TestFiles;
import tn.iit.stages.domain.FileFormat;

/**
 * Every address of the REST API, from the request to the database, on the demo records.
 * Each test is rolled back.
 */
@DemoApplicationTest
@Transactional
class ApiTests {

	private MockMvc mockMvc;

	private DemoRecords records;

	@Autowired
	private EntityManager entityManager;

	@BeforeEach
	void logIn(@Autowired WebApplicationContext context, @Autowired JdbcTemplate jdbc) {
		mockMvc = DemoLogin.loggedInEverySpace(context);
		records = new DemoRecords(jdbc);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			/api/admin/dashboard                  | $.byStatus.length()          | 4
			/api/admin/internships/{internship}   | $.summary.studentName        | Yessine Grati
			/api/admin/internships/{internship}/form | $.title                   | Portail de réservation en ligne
			/api/admin/students/{student}         | $.form.studentNumber         | GL-2401
			/api/admin/students/{student}         | $.deletable                  | false
			/api/admin/teachers/{teacher}         | $.form.email                 | leila.mansour@iit.test
			/api/admin/teachers/{teacher}         | $.passwordState              | CHOSEN
			/api/admin/companies/{company}        | $.name                       | Atelier Numérix
			/api/teacher/internships/{internship} | $.steps[?(@.id == {step})].completionPercent | 60
			/api/teacher/internships/{internship}/steps/{step}       | $.title     | Développement
			/api/teacher/internships/{internship}/meetings/{meeting} | $.agenda    | Point sur le développement
			/api/student/internship               | $.summary.companyName        | Atelier Numérix
			/api/student/deliverables/{deliverable} | $.title                    | Prototype
			""")
	void recordIsReturnedAsJson(String url, String path, String expected) throws Exception {
		mockMvc.perform(get(records.fill(url)))
			.andExpect(status().isOk())
			.andExpect(content().contentType(MediaType.APPLICATION_JSON))
			.andExpect(content().string(not(containsString("passwordHash"))))
			.andExpect(result -> assertThat(
					JsonPath.<Object>read(result.getResponse().getContentAsString(),
							records.fill(path))
						.toString())
				.contains(expected));
	}

	@ParameterizedTest
	@CsvSource({ "/api/admin/internships, internships", "/api/admin/students, students",
			"/api/admin/teachers, teachers", "/api/admin/companies, companies",
			"/api/teacher/internships, internships where supervisor_id = {teacher}",
			"/api/teacher/meetings, meetings m join internships i on i.id = m.internship_id where i.supervisor_id = {teacher}" })
	void listContainsEveryRecord(String url, String from) throws Exception {
		mockMvc.perform(get(url))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(records.count(records.fill(from)))));
	}

	@Test
	void listsAreFiltered() throws Exception {
		mockMvc.perform(get("/api/admin/internships").param("status", "IN_PROGRESS"))
			.andExpect(jsonPath("$[*].status", everyItem(is("IN_PROGRESS"))))
			.andExpect(jsonPath("$", hasSize(records.count("internships where status = 'IN_PROGRESS'"))));
		mockMvc.perform(get("/api/admin/internships").param("q", "  yessine "))
			.andExpect(jsonPath("$[*].studentName", everyItem(is("Yessine Grati"))))
			.andExpect(jsonPath("$", hasSize(1)));
		mockMvc.perform(get("/api/admin/internships").param("unsupervised", "true"))
			.andExpect(jsonPath("$[*].title", hasItem("Optimisation des tournées de livraison")));
		mockMvc.perform(get("/api/admin/students").param("toPlace", "true"))
			.andExpect(jsonPath("$[*].studentNumber", hasItem("RS-2420")))
			.andExpect(jsonPath("$[*].studentNumber", not(hasItem("GL-2401"))));
		mockMvc.perform(get("/api/admin/teachers").param("active", "true"))
			.andExpect(jsonPath("$[*].enabled", everyItem(is(true))));
	}

	@Test
	void administratorManagesAStudent() throws Exception {
		String created = create("/api/admin/students", """
				{"firstName": "  Ali ", "lastName": "Ben Salah", "email": "Ali.BenSalah@etudiant.test",
				 "studentNumber": "GL-2499", "program": "Génie logiciel", "enabled": true}
				""");
		assertThat(records.count("users where first_name = 'Ali' and email = 'ali.bensalah@etudiant.test'")).isEqualTo(1);
		mockMvc.perform(get(created))
			.andExpect(jsonPath("$.form.firstName").value("Ali"))
			.andExpect(jsonPath("$.passwordState").value("NONE"))
			.andExpect(jsonPath("$.deletable").value(true));

		send(PUT, created, """
				{"firstName": "Ali", "lastName": "Ben Salah", "email": "ali@etudiant.test",
				 "studentNumber": "GL-2499", "program": "Réseaux", "enabled": false}
				""").andExpect(status().isNoContent());
		assertThat(records.count("users where email = 'ali@etudiant.test' and not enabled")).isEqualTo(1);

		send(DELETE, created, null).andExpect(status().isNoContent());
		mockMvc.perform(get(created)).andExpect(status().isNotFound());
		refused(send(DELETE, "/api/admin/students/{student}", null), "STUDENT_LINKED");
	}

	@Test
	void administratorManagesATeacher() throws Exception {
		String teacher = """
				{"firstName": "Leïla", "lastName": "Autre", "email": "%s", "department": "Informatique",
				 "enabled": true}
				""";
		refused(send(POST, "/api/admin/teachers", teacher.formatted("leila.mansour@iit.test")), "EMAIL_TAKEN");
		String created = create("/api/admin/teachers", teacher.formatted("leila.autre@iit.test"));
		send(PUT, created, teacher.formatted("autre@iit.test")).andExpect(status().isNoContent());
		assertThat(records.count("users where email = 'autre@iit.test' and enabled")).isEqualTo(1);
		send(POST, created + "/temporary-password", null).andExpect(status().isOk())
			.andExpect(jsonPath("$.password").isNotEmpty());
		send(DELETE, created, null).andExpect(status().isNoContent());
		refused(send(DELETE, "/api/admin/teachers/{teacher}", null), "TEACHER_LINKED");
	}

	/**
	 * Without this check, a forgotten field would lock the person out.
	 */
	@Test
	void forgottenEnabledFieldDoesNotDisableTheAccount() throws Exception {
		send(PUT, "/api/admin/teachers/{teacher}", """
				{"firstName": "Leïla", "lastName": "Mansour", "email": "leila.mansour@iit.test",
				 "department": "Informatique"}
				""").andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.enabled").isNotEmpty());
		assertThat(records.count("users where email = 'leila.mansour@iit.test' and enabled")).isEqualTo(1);
	}

	@Test
	void administratorManagesACompany() throws Exception {
		String created = create("/api/admin/companies",
				"{\"name\": \"Société Neuve\", \"sector\": \"  \", \"contactEmail\": \"\"}");
		assertThat(records.count("companies where name = 'Société Neuve' and sector is null and contact_email is null"))
			.isEqualTo(1);
		send(PUT, created, "{\"name\": \"Société Neuve\", \"sector\": \"Conseil\"}").andExpect(status().isNoContent());
		mockMvc.perform(get(created)).andExpect(jsonPath("$.sector").value("Conseil"));
		send(DELETE, created, null).andExpect(status().isNoContent());
		refused(send(DELETE, "/api/admin/companies/{company}", null), "COMPANY_LINKED");
	}

	@Test
	void administratorManagesAnInternship() throws Exception {
		String internship = """
				{"studentId": %s, "companyId": {company}, "title": "%s", "startDate": "2027-03-01",
				 "endDate": "%s"}
				""";
		String student = records.id("students where student_number = 'RS-2420'");
		send(POST, "/api/admin/internships", internship.formatted(student, "Sauvegarde", "2027-02-01"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fields.endDateAfterStartDate[0]")
				.value("La date de fin doit être après la date de début."));

		String created = create("/api/admin/internships", internship.formatted(student, "Sauvegarde", "2027-06-30"));
		mockMvc.perform(get(created))
			.andExpect(jsonPath("$.summary.status").value("PLANNED"))
			.andExpect(jsonPath("$.summary.endDate").value("2027-06-30"));
		send(PUT, created, internship.formatted(student, "Sauvegarde des sites", "2027-07-31"))
			.andExpect(status().isNoContent());
		mockMvc.perform(get(created + "/form"))
			.andExpect(jsonPath("$.title").value("Sauvegarde des sites"))
			.andExpect(jsonPath("$.studentId").value(Integer.valueOf(student)))
			.andExpect(jsonPath("$.endDateAfterStartDate").doesNotExist());

		refused(send(POST, created + "/start", null), "SUPERVISOR_REQUIRED");
		send(PUT, created + "/supervisor", "{\"supervisorId\": {teacher}}").andExpect(status().isNoContent());
		send(POST, created + "/start", null).andExpect(status().isNoContent());
		refused(send(POST, created + "/complete", null), "STEPS_NOT_VALIDATED");
		send(POST, created + "/cancel", null).andExpect(status().isNoContent());
		assertThat(records.count("internships where title = 'Sauvegarde des sites' and status = 'CANCELLED'"))
			.isEqualTo(1);
		refused(mockMvc.perform(get(created + "/form")), "INTERNSHIP_CLOSED");
	}

	@Test
	void internshipIsCompletedOnceItsStepsAreValidated() throws Exception {
		entityManager.createNativeQuery(records.fill("""
				update progress_steps set completion_percent = 100, validated_at = now()
				where internship_id = {internship}
				""")).executeUpdate();

		send(POST, "/api/admin/internships/{internship}/complete", null).andExpect(status().isNoContent());
		mockMvc.perform(get("/api/student/internship")).andExpect(jsonPath("$.summary.status").value("COMPLETED"));
	}

	@Test
	void teacherManagesSteps() throws Exception {
		String steps = "/api/teacher/internships/{internship}/steps";
		String created = create(steps, "{\"title\": \"Soutenance\", \"dueDate\": \"2027-03-15\"}");
		send(PUT, created, "{\"title\": \"Soutenance finale\"}").andExpect(status().isNoContent());
		mockMvc.perform(get(created))
			.andExpect(jsonPath("$.title").value("Soutenance finale"))
			.andExpect(jsonPath("$.dueDate").isEmpty());
		send(DELETE, created, null).andExpect(status().isNoContent());
		refused(send(DELETE, steps + "/{step}", null), "STEP_ALREADY_BEGUN");

		refused(send(POST, steps + "/{step}/validate", null), "STEP_NOT_COMPLETE");
		send(PUT, "/api/student/steps/{step}/progress", "{\"completionPercent\": 100, \"comment\": \"Terminé\"}")
			.andExpect(status().isNoContent());
		send(POST, steps + "/{step}/validate", null).andExpect(status().isNoContent());
		assertThat(records.count("progress_steps where progress_comment = 'Terminé' and validated_at is not null"))
			.isEqualTo(1);
	}

	@Test
	void teacherManagesMeetingsAndObservations() throws Exception {
		String meetings = "/api/teacher/internships/{internship}/meetings";
		String created = create(meetings,
				"{\"scheduledAt\": \"2020-01-06T10:30\", \"location\": \"Salle A\", \"agenda\": \"Rattrapage\"}");
		send(PUT, created,
				"{\"scheduledAt\": \"2020-01-07T09:00\", \"location\": \"Salle B\", \"agenda\": \"Rattrapage\"}")
			.andExpect(status().isNoContent());
		mockMvc.perform(get(created)).andExpect(jsonPath("$.scheduledAt").value("2020-01-07T09:00:00"));
		send(PUT, created + "/report", "{\"summary\": \"Point fait\"}").andExpect(status().isNoContent());
		assertThat(records.count("meetings where agenda = 'Rattrapage' and status = 'HELD' and summary = 'Point fait'"))
			.isEqualTo(1);

		refused(send(PUT, meetings + "/{meeting}/report", "{\"summary\": \"Trop tôt\"}"), "MEETING_NOT_HELD_YET");
		send(POST, meetings + "/{meeting}/cancel", null).andExpect(status().isNoContent());

		send(POST, "/api/teacher/internships/{internship}/observations",
				"{\"type\": \"RECOMMENDATION\", \"content\": \"Ajouter des tests\"}")
			.andExpect(status().isCreated());
		mockMvc.perform(get("/api/student/internship"))
			.andExpect(jsonPath("$.observations[*].content", hasItem("Ajouter des tests")));
	}

	@Test
	void teacherNeitherReadsNorChangesAnInternshipOfSomeoneElse() throws Exception {
		String other = "/api/teacher/internships/"
				+ records.id("internships where title = 'Prévision de l''occupation des lits'");
		mockMvc.perform(get(other)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
		send(POST, other + "/steps", "{\"title\": \"Intrusion\"}").andExpect(status().isNotFound());
		send(POST, other + "/observations", "{\"type\": \"OBSERVATION\", \"content\": \"Intrusion\"}")
			.andExpect(status().isNotFound());
		// The internship is theirs, but not the step
		send(PUT, "/api/teacher/internships/{internship}/steps/"
				+ records.id("progress_steps where title = 'Modèle de référence'"), "{\"title\": \"Intrusion\"}")
			.andExpect(status().isNotFound());
		assertThat(records.count("progress_steps where title = 'Intrusion'")).isZero();
		assertThat(records.count("observations where content = 'Intrusion'")).isZero();
	}

	@Test
	void studentManagesDeliverables() throws Exception {
		send(POST, "/api/student/deliverables", "{\"title\": \"Rapport\", \"url\": \"javascript:alert(1)\"}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fields.url[0]", containsString("http:// ou https://")));

		String created = create("/api/student/deliverables",
				"{\"title\": \"Rapport\", \"url\": \"https://exemple.test/rapport\"}");
		send(PUT, created, "{\"title\": \"Rapport final\", \"description\": \"Version relue\"}")
			.andExpect(status().isNoContent());
		assertThat(records.count("deliverables where title = 'Rapport final' and url is null")).isEqualTo(1);
	}

	@Test
	void studentAttachesAFileThatTheThreeRolesDownload() throws Exception {
		String url = records.fill("/api/student/deliverables/{deliverable}/file");
		sendFile(url, "suivi.xlsx", TestFiles.XLSX).andExpect(status().isNoContent());
		mockMvc.perform(get("/api/student/internship"))
			.andExpect(jsonPath("$.deliverables[?(@.title == 'Prototype')].file.name", hasItem("suivi.xlsx")))
			.andExpect(jsonPath("$.deliverables[?(@.title == 'Prototype')].file.format", hasItem("XLSX")))
			.andExpect(jsonPath("$.deliverables[?(@.title == 'Prototype')].file.size", hasItem(TestFiles.XLSX.length)));
		for (String address : new String[] { url,
				"/api/teacher/internships/{internship}/deliverables/{deliverable}/file",
				"/api/admin/internships/{internship}/deliverables/{deliverable}/file" }) {
			mockMvc.perform(get(records.fill(address)))
				.andExpect(status().isOk())
				.andExpect(content().contentType(FileFormat.XLSX.getMediaType()))
				.andExpect(header().string("Content-Disposition", containsString("attachment;")))
				.andExpect(content().bytes(TestFiles.XLSX));
		}

		refused(sendFile(url, "lettre.xlsx", TestFiles.DOCX), "FILE_NOT_RECOGNIZED");
		assertThat(records.count("deliverables where file_name = 'suivi.xlsx'")).isEqualTo(1);
		send(DELETE, url, null).andExpect(status().isNoContent());
		assertThat(records.count("file_contents where id not in (select content_id from deliverables where content_id is not null)"))
			.isZero();
		mockMvc.perform(get(url)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void missingFileIsExplained() throws Exception {
		String url = records.fill("/api/student/deliverables/{deliverable}/file");
		problem(mockMvc.perform(multipart(PUT, url)), 400, "BAD_REQUEST", "Aucun fichier reçu.");
		problem(sendFile(url, "", new byte[0]), 400, "BAD_REQUEST", "Aucun fichier reçu.");
		problem(send(PUT, url, "{}"), 400, "BAD_REQUEST", "Les données envoyées sont illisibles.");
	}

	@Test
	void studentNeitherReadsNorChangesTheWorkOfSomeoneElse() throws Exception {
		String deliverable = "/api/student/deliverables/"
				+ records.id("deliverables where title = 'Description des données'");
		mockMvc.perform(get(deliverable)).andExpect(status().isNotFound());
		send(PUT, deliverable, "{\"title\": \"X\"}").andExpect(status().isNotFound());
		sendFile(deliverable + "/file", "rapport.pdf", TestFiles.PDF).andExpect(status().isNotFound());
		send(DELETE, deliverable + "/file", null).andExpect(status().isNotFound());
		send(PUT, "/api/student/steps/" + records.id("progress_steps where title = 'Modèle de référence'")
				+ "/progress", "{\"completionPercent\": 100}")
			.andExpect(status().isNotFound());
	}

	@Test
	void everyInvalidFieldIsReported() throws Exception {
		send(POST, "/api/admin/students", """
				{"firstName": " ", "lastName": "Ben Salah", "email": "pas-un-email",
				 "studentNumber": "%s", "enabled": true}
				""".formatted("x".repeat(31))).andExpect(status().isBadRequest())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("INVALID_FIELDS"))
			.andExpect(jsonPath("$.instance").value("/api/admin/students"))
			.andExpect(jsonPath("$.fields.length()").value(4))
			.andExpect(jsonPath("$.fields.firstName[0]").value("Ce champ est obligatoire."))
			.andExpect(jsonPath("$.fields.program[0]").value("Ce champ est obligatoire."))
			.andExpect(jsonPath("$.fields.email[0]").value("Saisissez une adresse email valide."))
			.andExpect(jsonPath("$.fields.studentNumber[0]").value("Ce texte est trop long : 30 caractères au maximum."));
	}

	@ParameterizedTest
	@CsvSource({ "101, Saisissez un nombre entre 0 et 100.", "-1, Saisissez un nombre entre 0 et 100.",
			"50.5, Saisissez un nombre entier.", "'\"beaucoup\"', Saisissez un nombre entier.",
			"null, Ce champ est obligatoire.", "'\"\"', Ce champ est obligatoire." })
	void impossibleProgressIsReportedOnItsField(String percent, String reason) throws Exception {
		send(PUT, "/api/student/steps/{step}/progress", "{\"completionPercent\": " + percent + "}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fields.completionPercent[0]").value(reason));
	}

	@Test
	void valueOfTheWrongTypeIsReportedOnItsField() throws Exception {
		send(POST, "/api/teacher/internships/{internship}/steps", "{\"title\": \"X\", \"dueDate\": \"2027-02-30\"}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fields.dueDate[0]").value("Saisissez une date valide."));
		send(POST, "/api/teacher/internships/{internship}/observations", "{\"type\": \"AUTRE\", \"content\": \"X\"}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fields.type[0]").value("Cette valeur est incorrecte."));
		mockMvc.perform(get("/api/admin/internships").param("status", "AUTRE"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fields.status[0]").value("Cette valeur est incorrecte."));
	}

	@ParameterizedTest
	@ValueSource(strings = { "{", "", "[]", "\"texte\"" })
	void unreadableBodyIsRefused(String body) throws Exception {
		send(POST, "/api/admin/companies", body).andExpect(status().isBadRequest())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("BAD_REQUEST"))
			.andExpect(jsonPath("$.detail").value("Les données envoyées sont illisibles."));
	}

	/**
	 * A person who opens such an address in a browser also reads JSON.
	 */
	@ParameterizedTest
	@ValueSource(strings = { "*/*", "application/json", "text/html" })
	void wrongRequestIsExplainedInJson(String accept) throws Exception {
		problem(mockMvc.perform(get("/api/inconnu").header("Accept", accept)), 404, "NOT_FOUND",
				"Cette adresse est introuvable.");
		problem(mockMvc.perform(get("/api/admin/students/abc").header("Accept", accept)), 400, "BAD_REQUEST",
				"Cette adresse contient une valeur incorrecte.");
		problem(mockMvc.perform(request(PATCH, "/api/admin/students").header("Accept", accept)), 405,
				"METHOD_NOT_ALLOWED", "Cette adresse ne permet pas cette action.")
			.andExpect(header().string("Allow", containsString("POST")));
		problem(mockMvc.perform(post("/api/admin/companies").header("Accept", accept)
			.contentType(MediaType.APPLICATION_FORM_URLENCODED)
			.content("name=X")), 415,
				"UNSUPPORTED_MEDIA_TYPE", "Les données doivent être envoyées en JSON.");
	}

	private static ResultActions problem(ResultActions result, int status, String code, String detail)
			throws Exception {
		return result.andExpect(status().is(status))
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.status").value(status))
			.andExpect(jsonPath("$.code").value(code))
			.andExpect(jsonPath("$.detail").value(detail));
	}

	private static void refused(ResultActions result, String rule) throws Exception {
		result.andExpect(status().isConflict())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value(rule))
			.andExpect(jsonPath("$.detail").isNotEmpty());
	}

	/**
	 * Returns the address of the new record, after checking that it can be read.
	 */
	private String create(String url, String body) throws Exception {
		String location = send(POST, url, body).andExpect(status().isCreated())
			.andReturn()
			.getResponse()
			.getHeader("Location");
		assertThat(location).startsWith(records.fill(url) + "/");
		mockMvc.perform(get(location)).andExpect(status().isOk());
		return location;
	}

	private ResultActions sendFile(String url, String name, byte[] content) throws Exception {
		return perform(multipart(PUT, url).file(new MockMultipartFile("file", name, null, content)));
	}

	private ResultActions send(HttpMethod method, String url, String body) throws Exception {
		var request = request(method, records.fill(url));
		if (body != null) {
			request.contentType(MediaType.APPLICATION_JSON).content(records.fill(body));
		}
		return perform(request);
	}

	private ResultActions perform(RequestBuilder request) throws Exception {
		ResultActions result = mockMvc.perform(request);
		// The test shares the transaction of the application: write its changes and forget them
		entityManager.flush();
		entityManager.clear();
		return result;
	}

}
