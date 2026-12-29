package tn.iit.stages.dto;

import tn.iit.stages.domain.PasswordState;

/**
 * The account of a student or a teacher: the values that can be edited, and what else can
 * be done with it.
 */
public record AccountDetails<F>(F form, PasswordState passwordState, boolean deletable) {
}
