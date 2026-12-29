package tn.iit.stages.dto;

import java.time.LocalDateTime;

/**
 * The url is null when there is none or when it is not a web address. The file is null when
 * there is none.
 */
public record DeliverableDetails(Long id, String title, String description, String url, FileDetails file,
		LocalDateTime submittedAt) {
}
