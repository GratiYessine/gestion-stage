package tn.iit.stages.config;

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
import tn.iit.stages.repository.UserRepository;
import tn.iit.stages.service.AccountService;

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
			"leila.mansour@iit.test", "yasmine.gharbi@etudiant.test");

	private final UserRepository users;

	private final AccountService accounts;

	private final DataSource dataSource;

	private final String password;

	DemoDataLoader(UserRepository users, AccountService accounts, DataSource dataSource,
			@Value("${app.demo.password}") String password) {
		this.users = users;
		this.accounts = accounts;
		this.dataSource = dataSource;
		this.password = password;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (users.count() == 0) {
			ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
					new ClassPathResource("db/demo/demo-data.sql"));
			populator.setSqlScriptEncoding("UTF-8");
			populator.execute(dataSource);
		}
		if (StringUtils.hasText(password)) {
			ACCOUNTS_WITH_PASSWORD.forEach(email -> accounts.setFirstPassword(email, password));
		}
		else {
			log.warn("DEMO_PASSWORD is not set: the demo accounts have no password. See .env.example");
		}
	}

}
