package tn.iit.stages.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * What is shown about the file of a deliverable, without its content. The size is in bytes.
 */
@Embeddable
public record AttachedFile(@Column(name = "file_name") String name,
		@Enumerated(EnumType.STRING) @Column(name = "file_format") FileFormat format,
		@Column(name = "file_size") int size) {

	public static final int MAX_NAME_LENGTH = 255;

}
