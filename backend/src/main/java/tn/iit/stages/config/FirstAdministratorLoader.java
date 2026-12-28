package tn.iit.stages.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tn.iit.stages.service.AccountService;

/**
 * Creates the first administrator from ADMIN_EMAIL and ADMIN_PASSWORD, because every other
 * account is created by an administrator. Runs after the demo records, which have one.
 */
@Component
@Order(2)
class FirstAdministratorLoader implements ApplicationRunner {

	private final AccountService accounts;

	private final String email;

	private final String password;

	FirstAdministratorLoader(AccountService accounts, @Value("${app.admin.email}") String email,
			@Value("${app.admin.password}") String password) {
		this.accounts = accounts;
		this.email = email;
		this.password = password;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (StringUtils.hasText(email) && StringUtils.hasText(password)) {
			accounts.createFirstAdministrator(email, password);
		}
	}

}
