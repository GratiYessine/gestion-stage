package tn.iit.stages.dto;

import java.time.LocalDateTime;
import tn.iit.stages.domain.Role;

/**
 * Someone waiting for the administration to give them a new password.
 */
public record PasswordRequest(Long userId, String name, String email, Role role, LocalDateTime requestedAt) {
}
