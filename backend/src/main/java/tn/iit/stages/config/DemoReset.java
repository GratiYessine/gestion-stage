package tn.iit.stages.config;

import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Empties the database at each start of the public demonstration, so that the changes of
 * the visitors do not last. {@link DemoDataLoader} then adds the fictional records again.
 * Deletes everything: needs both the demo profile and DEMO_RESET, set only in render.yaml.
 */
@Component
@Profile("demo")
@ConditionalOnBooleanProperty("app.demo.reset")
class DemoReset implements FlywayMigrationStrategy {

	@Override
	public void migrate(Flyway flyway) {
		Flyway.configure().configuration(flyway.getConfiguration()).cleanDisabled(false).load().clean();
		flyway.migrate();
	}

}
