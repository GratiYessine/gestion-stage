package tn.iit.stages.config;

import javax.sql.DataSource;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import tn.iit.stages.repository.UserRepository;

/**
 * Fills an empty database with fictional records. Active only with the demo profile, and
 * never touches a database that already has users.
 */
@Component
@Profile("demo")
class DemoDataLoader implements ApplicationRunner {

	private final UserRepository users;

	private final DataSource dataSource;

	DemoDataLoader(UserRepository users, DataSource dataSource) {
		this.users = users;
		this.dataSource = dataSource;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (users.count() == 0) {
			ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
					new ClassPathResource("db/demo/demo-data.sql"));
			populator.setSqlScriptEncoding("UTF-8");
			populator.execute(dataSource);
		}
	}

}
