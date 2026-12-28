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

/**
 * Information about a deliverable, with an optional link. Files are not stored.
 */
@Entity
@Table(name = "deliverables")
public class Deliverable {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "internship_id")
	private Internship internship;

	@Column(nullable = false)
	private String title;

	private String description;

	private String url;

	@Column(nullable = false)
	private Instant submittedAt;

	protected Deliverable() {
	}

	Deliverable(Internship internship, String title, String description, String url, Instant submittedAt) {
		this.internship = internship;
		this.title = title;
		this.description = description;
		this.url = url;
		this.submittedAt = submittedAt;
	}

	public void update(String title, String description, String url) {
		this.title = title;
		this.description = description;
		this.url = url;
	}

	public Long getId() {
		return id;
	}

	public Internship getInternship() {
		return internship;
	}

	public String getTitle() {
		return title;
	}

	public String getDescription() {
		return description;
	}

	public String getUrl() {
		return url;
	}

	public Instant getSubmittedAt() {
		return submittedAt;
	}

}
