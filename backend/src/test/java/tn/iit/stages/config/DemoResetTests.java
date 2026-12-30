package tn.iit.stages.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import tn.iit.stages.DemoLogin;
import tn.iit.stages.TestcontainersConfiguration;
import tn.iit.stages.dto.PasswordRequestForm;
import tn.iit.stages.repository.InternshipRepository;
import tn.iit.stages.repository.UserRepository;
import tn.iit.stages.service.AccountService;

@SpringBootTest(properties = { "app.demo.reset=true", "app.demo.password=" + DemoLogin.PASSWORD })
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
class DemoResetTests {

	@Autowired
	private DemoReset reset;

	@Autowired
	private DemoDataLoader loader;

	@Autowired
	private Flyway flyway;

	@Autowired
	private AccountService accounts;

	@Autowired
	private UserRepository users;

	@Autowired
	private InternshipRepository internships;

	@Test
	void nextStartForgetsTheChangesOfTheVisitors() throws Exception {
		long usersBefore = users.count();
		long internshipsBefore = internships.count();
		accounts.requestPassword(new PasswordRequestForm("leila.mansour@iit.test"));
		internships.deleteAll();
		assertThat(internships.count()).isZero();

		reset.migrate(flyway);
		assertThat(users.count()).isZero();
		loader.run(new DefaultApplicationArguments());

		assertThat(users.count()).isEqualTo(usersBefore).isPositive();
		assertThat(internships.count()).isEqualTo(internshipsBefore).isPositive();
		assertThat(users.findByEmail("leila.mansour@iit.test").orElseThrow().getPasswordRequestedAt()).isNull();
	}

	@Test
	void needsTheDemoProfileAndTheSetting() {
		ApplicationContextRunner application = new ApplicationContextRunner().withUserConfiguration(DemoReset.class);
		String setting = "app.demo.reset=true";
		String profile = "spring.profiles.active=demo";

		application.run(context -> assertThat(context).doesNotHaveBean(DemoReset.class));
		application.withPropertyValues(setting).run(context -> assertThat(context).doesNotHaveBean(DemoReset.class));
		application.withPropertyValues(profile).run(context -> assertThat(context).doesNotHaveBean(DemoReset.class));
		application.withPropertyValues(profile, setting).run(context -> assertThat(context).hasSingleBean(DemoReset.class));
	}

}
