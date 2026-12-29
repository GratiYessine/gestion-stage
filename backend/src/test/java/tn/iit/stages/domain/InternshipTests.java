package tn.iit.stages.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import tn.iit.stages.TestData;

class InternshipTests {

	private final Internship internship = TestData.internship(TestData.student("s"), TestData.company());

	@Test
	void startsPlannedWithoutSupervisor() {
		assertThat(internship.getStatus()).isEqualTo(InternshipStatus.PLANNED);
		assertThat(internship.getSupervisor()).isNull();
	}

	@Test
	void endDateMustBeAfterStartDate() {
		LocalDate day = TestData.START;
		assertThatIllegalArgumentException().isThrownBy(
				() -> new Internship(TestData.student("s"), TestData.company(), "Stage", null, day, day));
	}

	@Test
	void supervisorCanBeReplaced() {
		Teacher second = TestData.teacher("t2");
		internship.assignSupervisor(TestData.teacher("t1"));
		internship.assignSupervisor(second);
		assertThat(internship.getSupervisor()).isSameAs(second);
	}

	@Test
	void progressIsZeroWithoutSteps() {
		assertThat(internship.progressPercent()).isZero();
	}

	@Test
	void progressIsTheAverageOfTheStepsRoundedDown() {
		internship.addStep(1, "Analyse", null).declareProgress(100, null);
		internship.addStep(2, "Réalisation", null).declareProgress(100, null);
		internship.addStep(3, "Rapport", null).declareProgress(99, null);
		assertThat(internship.progressPercent()).isEqualTo(99);
	}

}
