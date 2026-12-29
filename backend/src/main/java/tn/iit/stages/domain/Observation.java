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
import java.time.Instant;
import java.util.Objects;

/**
 * An observation or recommendation. It keeps its author even if the internship later
 * changes supervisor.
 */
@Entity
@Table(name = "observations")
public class Observation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "internship_id")
	private Internship internship;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "author_id")
	private Teacher author;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ObservationType type;

	@Column(nullable = false)
	private String content;

	@Column(nullable = false)
	private Instant createdAt;

	protected Observation() {
	}

	Observation(Internship internship, Teacher author, ObservationType type, String content, Instant createdAt) {
		this.internship = internship;
		this.author = Objects.requireNonNull(author);
		this.type = type;
		this.content = content;
		this.createdAt = createdAt;
	}

	public Long getId() {
		return id;
	}

	public Internship getInternship() {
		return internship;
	}

	public Teacher getAuthor() {
		return author;
	}

	public ObservationType getType() {
		return type;
	}

	public String getContent() {
		return content;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

}
