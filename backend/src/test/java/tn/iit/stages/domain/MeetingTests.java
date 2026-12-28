package tn.iit.stages.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import tn.iit.stages.TestData;

class MeetingTests {

	private static final LocalDateTime AT = LocalDateTime.of(2027, 3, 1, 10, 0);

	private final Meeting meeting = TestData.internship(TestData.student("s1"), TestData.company())
		.addMeeting(AT, "Salle A", "Démarrage");

	@Test
	void plannedMeetingCanMoveOrBeCancelled() {
		meeting.reschedule(AT.plusDays(1), "Salle B", "Point");
		assertThat(meeting.getScheduledAt()).isEqualTo(AT.plusDays(1));

		meeting.cancel();
		assertThat(meeting.getStatus()).isEqualTo(MeetingStatus.CANCELLED);
		assertThatIllegalStateException().isThrownBy(() -> meeting.reschedule(AT, "Salle A", "Point"));
		assertThatIllegalStateException().isThrownBy(() -> meeting.report("Compte rendu"));
	}

	@Test
	void reportMakesTheMeetingHeldAndCanBeCorrected() {
		meeting.report("Premier texte");
		meeting.report("Texte corrigé");

		assertThat(meeting.getStatus()).isEqualTo(MeetingStatus.HELD);
		assertThat(meeting.getSummary()).isEqualTo("Texte corrigé");
		assertThatIllegalStateException().isThrownBy(meeting::cancel);
	}

}
