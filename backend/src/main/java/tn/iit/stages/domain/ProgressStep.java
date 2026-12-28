package tn.iit.stages.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * One stage of an internship. The student declares its progress and the supervisor
 * validates it once it is complete.
 */
@Entity
@Table(name = "progress_steps")
public class ProgressStep {

	private static final int COMPLETE = 100;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "internship_id")
	private Internship internship;

	@Column(nullable = false)
	private int position;

	@Column(nullable = false)
	private String title;

	private LocalDate dueDate;

	@Column(nullable = false)
	private int completionPercent;

	private String progressComment;

	private Instant validatedAt;

	protected ProgressStep() {
	}

	ProgressStep(Internship internship, int position, String title, LocalDate dueDate) {
		this.internship = internship;
		this.position = position;
		this.title = title;
		this.dueDate = dueDate;
	}

	public void update(String title, LocalDate dueDate) {
		requireNotValidated();
		this.title = title;
		this.dueDate = dueDate;
	}

	public void declareProgress(int percent, String comment) {
		if (percent < 0 || percent > COMPLETE) {
			throw new IllegalArgumentException("Progress must be between 0 and 100");
		}
		requireNotValidated();
		this.completionPercent = percent;
		this.progressComment = comment;
	}

	public void validate(Instant at) {
		requireNotValidated();
		if (completionPercent < COMPLETE) {
			throw new IllegalStateException("Only a completed step can be validated");
		}
		this.validatedAt = Objects.requireNonNull(at);
	}

	public StepStatus status() {
		if (validatedAt != null) {
			return StepStatus.VALIDATED;
		}
		if (completionPercent == COMPLETE) {
			return StepStatus.DONE;
		}
		return completionPercent > 0 ? StepStatus.IN_PROGRESS : StepStatus.TODO;
	}

	private void requireNotValidated() {
		if (validatedAt != null) {
			throw new IllegalStateException("A validated step can no longer change");
		}
	}

	public Long getId() {
		return id;
	}

	public Internship getInternship() {
		return internship;
	}

	public int getPosition() {
		return position;
	}

	public String getTitle() {
		return title;
	}

	public LocalDate getDueDate() {
		return dueDate;
	}

	public int getCompletionPercent() {
		return completionPercent;
	}

	public String getProgressComment() {
		return progressComment;
	}

	public Instant getValidatedAt() {
		return validatedAt;
	}

}
