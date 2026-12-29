package tn.iit.stages.service;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.iit.stages.TestcontainersConfiguration;

/**
 * Tests the services that change data, on a temporary database, on 1 April 2027 at 9:00 in
 * Tunis.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@DataJpaTest
@Import({ TestcontainersConfiguration.class, AccountService.class, PeopleService.class, CompanyService.class,
		InternshipAdminService.class, SupervisionService.class, StudentWorkService.class, DashboardService.class,
		InternshipMapper.class,
		ServiceRulesTest.Environment.class })
@interface ServiceRulesTest {

	Instant NOW = Instant.parse("2027-04-01T08:00:00Z");

	@TestConfiguration(proxyBeanMethods = false)
	class Environment {

		@Bean
		Clock clock() {
			return Clock.fixed(NOW, ZoneId.of("Africa/Tunis"));
		}

		/** Same algorithm as the application, with its lowest cost. */
		@Bean
		PasswordEncoder passwordEncoder() {
			return new BCryptPasswordEncoder(4);
		}

	}

}
