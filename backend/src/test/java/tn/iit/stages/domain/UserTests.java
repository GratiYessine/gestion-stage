package tn.iit.stages.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tn.iit.stages.TestData;

class UserTests {

	@Test
	void roleComesFromTheKindOfUser() {
		assertThat(new Administrator("A", "B", "admin@iit.test", "hash").role()).isEqualTo(Role.ADMIN);
		assertThat(TestData.teacher("t").role()).isEqualTo(Role.TEACHER);
		assertThat(TestData.student("s").role()).isEqualTo(Role.STUDENT);
	}

	@Test
	void emailIsNormalized() {
		assertThat(new Administrator("A", "B", " Admin@IIT.Test ", "hash").getEmail()).isEqualTo("admin@iit.test");
	}

}
