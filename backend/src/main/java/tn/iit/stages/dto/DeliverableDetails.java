package tn.iit.stages.dto;

import java.time.LocalDateTime;

/**
 * The url is null when there is none or when it is not a web address.
 */
public record DeliverableDetails(Long id, String title, String description, String url, LocalDateTime submittedAt) {
}
