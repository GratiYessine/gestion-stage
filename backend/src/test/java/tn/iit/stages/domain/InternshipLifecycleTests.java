package tn.iit.stages.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import tn.iit.stages.TestData;

class InternshipLifecycleTests {

	private final Internship internship = TestData.internship(TestData.student("s1"), TestData.company());

	@Test
	void startsOnlyWithASupervisor() {
		assertThatIllegalStateException().isThrownBy(internship::start);

		internship.assignSupervisor(TestData.teacher("t1"));
		internship.start();

		assertThat(internship.getStatus()).isEqualTo(InternshipStatus.IN_PROGRESS);
		assertThatIllegalStateException().isThrownBy(internship::start);
	}

	@Test
	void completesOnlyWhenEveryStepIsValidated() {
		internship.assignSupervisor(TestData.teacher("t1"));
		internship.start();
		assertThatIllegalStateException().isThrownBy(internship::complete);

		ProgressStep step = internship.addStep(1, "Conception", null);
		assertThatIllegalStateException().isThrownBy(internship::complete);

		step.declareProgress(100, null);
		assertThatIllegalStateException().isThrownBy(internship::complete);

		step.validate(Instant.EPOCH);
		internship.complete();
		assertThat(internship.getStatus()).isEqualTo(InternshipStatus.COMPLETED);
		assertThatIllegalStateException().isThrownBy(internship::cancel);
	}

	@Test
	void onlyAStepThatHasNotBegunIsRemoved() {
		ProgressStep first = internship.addStep(internship.nextStepPosition(), "Première", null);
		ProgressStep second = internship.addStep(internship.nextStepPosition(), "Deuxième", null);
		second.declareProgress(10, null);

		assertThatIllegalStateException().isThrownBy(() -> internship.removeStep(second));
		internship.removeStep(first);

		assertThat(internship.getSteps()).containsExactly(second);
		assertThat(internship.nextStepPosition()).isEqualTo(3);
	}

}
