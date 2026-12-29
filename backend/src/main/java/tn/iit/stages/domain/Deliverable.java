package tn.iit.stages.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Information about a deliverable, with an optional link and an optional file.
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

	@Embedded
	private AttachedFile file;

	/** Read from the database only when it is used. */
	@OneToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "content_id")
	private FileContent content;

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

	/**
	 * Replaces the current file, if there is one.
	 */
	public void attachFile(String name, FileFormat format, byte[] bytes) {
		if (bytes.length == 0 || bytes.length > FileFormat.MAX_SIZE) {
			throw new IllegalStateException("A file must have between 1 and " + FileFormat.MAX_SIZE + " bytes");
		}
		file = new AttachedFile(name, format, bytes.length);
		content = new FileContent(bytes);
	}

	public void removeFile() {
		file = null;
		content = null;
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

	/** Null when there is no file. */
	public AttachedFile getFile() {
		return file;
	}

	/** Null when there is no file. */
	public FileContent getContent() {
		return content;
	}

	public Instant getSubmittedAt() {
		return submittedAt;
	}

}
