package tn.iit.stages.config;

import java.io.IOException;
import java.util.List;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tn.iit.stages.dto.FileUpload;
import tn.iit.stages.repository.UserRepository;
import tn.iit.stages.service.AccountService;
import tn.iit.stages.service.InternshipService;
import tn.iit.stages.service.StudentWorkService;

/**
 * Fills an empty database with fictional records, and gives DEMO_PASSWORD to one account
 * per role. Active only with the demo profile. Never adds records to a database that
 * already has users, and never replaces a password.
 */
@Component
@Profile("demo")
@Order(1)
class DemoDataLoader implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

	/** Administrator, teacher and student. */
	private static final List<String> ACCOUNTS_WITH_PASSWORD = List.of("nadia.ferchichi@iit.test",
			"leila.mansour@iit.test", "yessine.grati@etudiant.test");

	/** One file for each demo deliverable. The documents are as fictional as the records. */
	private static final List<DemoFile> FILES = List.of(
			new DemoFile("yessine.grati@etudiant.test", "Cahier des charges", "cahier-des-charges.pdf"),
			new DemoFile("yessine.grati@etudiant.test", "Dossier de conception", "dossier-de-conception.pdf"),
			new DemoFile("yessine.grati@etudiant.test", "Prototype", "retours-demonstration.xlsx"),
			new DemoFile("omar.jaziri@etudiant.test", "Dossier de conception", "conception-suivi-livraisons.pdf"),
			new DemoFile("ines.chaabane@etudiant.test", "Description des données", "description-des-donnees.xlsx"));

	private final UserRepository users;

	private final AccountService accounts;

	private final InternshipService internships;

	private final StudentWorkService work;

	private final DataSource dataSource;

	private final String password;

	DemoDataLoader(UserRepository users, AccountService accounts, InternshipService internships,
			StudentWorkService work, DataSource dataSource, @Value("${app.demo.password}") String password) {
		this.users = users;
		this.accounts = accounts;
		this.internships = internships;
		this.work = work;
		this.dataSource = dataSource;
		this.password = password;
	}

	@Override
	public void run(ApplicationArguments args) throws IOException {
		if (users.count() == 0) {
			ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
					new ClassPathResource("db/demo/demo-data.sql"));
			populator.setSqlScriptEncoding("UTF-8");
			populator.execute(dataSource);
			for (DemoFile file : FILES) {
				attach(file);
			}
		}
		if (StringUtils.hasText(password)) {
			ACCOUNTS_WITH_PASSWORD.forEach(email -> accounts.setFirstPassword(email, password));
		}
		else {
			log.warn("DEMO_PASSWORD is not set: the demo accounts have no password. See .env.example");
		}
	}

	/**
	 * Goes through the same checks as a file sent by the student.
	 */
	private void attach(DemoFile file) throws IOException {
		Long studentId = users.findByEmail(file.student()).orElseThrow().getId();
		Long deliverableId = internships.findForStudent(studentId)
			.orElseThrow()
			.deliverables()
			.stream()
			.filter(deliverable -> deliverable.title().equals(file.deliverable()))
			.findFirst()
			.orElseThrow()
			.id();
		byte[] content = new ClassPathResource("db/demo/files/" + file.name()).getContentAsByteArray();
		work.attachFile(studentId, deliverableId, new FileUpload(file.name(), content));
	}

	private record DemoFile(String student, String deliverable, String name) {
	}

}
