package tn.iit.stages.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "meetings")
public class Meeting {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "internship_id")
	private Internship internship;

	@Column(nullable = false)
	private LocalDateTime scheduledAt;

	private String location;

	private String agenda;

	private String summary;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private MeetingStatus status = MeetingStatus.PLANNED;

	protected Meeting() {
	}

	Meeting(Internship internship, LocalDateTime scheduledAt, String location, String agenda) {
		this.internship = internship;
		this.scheduledAt = scheduledAt;
		this.location = location;
		this.agenda = agenda;
	}

	public void reschedule(LocalDateTime scheduledAt, String location, String agenda) {
		requirePlanned();
		this.scheduledAt = scheduledAt;
		this.location = location;
		this.agenda = agenda;
	}

	public void cancel() {
		requirePlanned();
		this.status = MeetingStatus.CANCELLED;
	}

	/**
	 * Writes or corrects the report. The meeting is then held.
	 */
	public void report(String summary) {
		if (status == MeetingStatus.CANCELLED) {
			throw new IllegalStateException("A cancelled meeting has no report");
		}
		this.summary = summary;
		this.status = MeetingStatus.HELD;
	}

	private void requirePlanned() {
		if (status != MeetingStatus.PLANNED) {
			throw new IllegalStateException("Only a planned meeting can change");
		}
	}

	public Long getId() {
		return id;
	}

	public Internship getInternship() {
		return internship;
	}

	public LocalDateTime getScheduledAt() {
		return scheduledAt;
	}

	public String getLocation() {
		return location;
	}

	public String getAgenda() {
		return agenda;
	}

	public String getSummary() {
		return summary;
	}

	public MeetingStatus getStatus() {
		return status;
	}

}
