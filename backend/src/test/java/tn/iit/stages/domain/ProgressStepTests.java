package tn.iit.stages.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import tn.iit.stages.TestData;

class ProgressStepTests {

	private static final Instant NOW = Instant.parse("2027-03-01T09:00:00Z");

	private final ProgressStep step = TestData.internship(TestData.student("s"), TestData.company())
		.addStep(1, "Analyse", null);

	@ParameterizedTest
	@CsvSource({ "0, TODO", "1, IN_PROGRESS", "99, IN_PROGRESS", "100, DONE" })
	void statusFollowsTheDeclaredProgress(int percent, StepStatus expected) {
		step.declareProgress(percent, "Commentaire");
		assertThat(step.status()).isEqualTo(expected);
	}

	@ParameterizedTest
	@ValueSource(ints = { -1, 101 })
	void progressOutsideZeroToHundredIsRejected(int percent) {
		assertThatIllegalArgumentException().isThrownBy(() -> step.declareProgress(percent, null));
	}

	@Test
	void incompleteStepCannotBeValidated() {
		step.declareProgress(99, null);
		assertThatIllegalStateException().isThrownBy(() -> step.validate(NOW));
		assertThat(step.status()).isEqualTo(StepStatus.IN_PROGRESS);
	}

	@Test
	void validatedStepIsLocked() {
		step.declareProgress(100, "Terminé");
		step.validate(NOW);

		assertThat(step.status()).isEqualTo(StepStatus.VALIDATED);
		assertThatIllegalStateException().isThrownBy(() -> step.declareProgress(50, null));
		assertThatIllegalStateException().isThrownBy(() -> step.validate(NOW.plusSeconds(1)));
		assertThat(step.getCompletionPercent()).isEqualTo(100);
		assertThat(step.getValidatedAt()).isEqualTo(NOW);
	}

}
