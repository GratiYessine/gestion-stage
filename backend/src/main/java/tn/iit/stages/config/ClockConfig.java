package tn.iit.stages.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ClockConfig {

	/**
	 * Current time in the institution's time zone. Injected so that tests can fix it.
	 */
	@Bean
	Clock clock(@Value("${app.time-zone}") ZoneId timeZone) {
		return Clock.system(timeZone);
	}

}
