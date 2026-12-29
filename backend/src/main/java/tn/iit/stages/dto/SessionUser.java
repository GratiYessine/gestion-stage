package tn.iit.stages.dto;

import tn.iit.stages.domain.Role;

/**
 * What a client-side interface needs to know about the person who is logged in.
 */
public record SessionUser(String name, String email, Role role, boolean passwordTemporary) {

	public static SessionUser of(CurrentUser user) {
		return new SessionUser(user.getName(), user.getUsername(), user.getRole(), user.isPasswordTemporary());
	}

}
