package tn.iit.stages.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import tn.iit.stages.TestData;

class UserTests {

	@Test
	void roleComesFromTheKindOfUser() {
		assertThat(new Administrator("A", "B", "admin@iit.test").role()).isEqualTo(Role.ADMIN);
		assertThat(TestData.teacher("t").role()).isEqualTo(Role.TEACHER);
		assertThat(TestData.student("s").role()).isEqualTo(Role.STUDENT);
	}

	@Test
	void passwordIsMissingThenTemporaryThenChosen() {
		User user = TestData.student("s");
		assertThat(user.passwordState()).isEqualTo(PasswordState.NONE);
		assertThat(user.getPasswordHash()).isEqualTo(User.NO_PASSWORD);

		user.giveTemporaryPassword("hash", Instant.EPOCH);
		assertThat(user.passwordState()).isEqualTo(PasswordState.TEMPORARY);

		user.choosePassword("other hash", Instant.EPOCH.plusNanos(1_999));
		assertThat(user.passwordState()).isEqualTo(PasswordState.CHOSEN);
		assertThat(user.getPasswordChangedAt()).isEqualTo(Instant.EPOCH.plusNanos(1_000));
	}

	@Test
	void passwordRequestKeepsItsFirstDateAndEndsWithANewPassword() {
		User user = TestData.student("s");
		user.requestPassword(Instant.EPOCH);
		user.requestPassword(Instant.EPOCH.plusSeconds(60));
		assertThat(user.getPasswordRequestedAt()).isEqualTo(Instant.EPOCH);

		user.giveTemporaryPassword("hash", Instant.EPOCH);
		assertThat(user.getPasswordRequestedAt()).isNull();
	}

	@Test
	void emailIsNormalized() {
		assertThat(new Administrator("A", "B", " Admin@IIT.Test ").getEmail()).isEqualTo("admin@iit.test");
	}

}
