package tn.iit.stages.dto;

import java.io.Serial;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import tn.iit.stages.domain.Role;

/**
 * The person who is logged in, kept in the session. It has no setter, so that no request
 * parameter can change it.
 */
public final class CurrentUser implements UserDetails, CredentialsContainer {

	@Serial
	private static final long serialVersionUID = 1L;

	private final Long id;

	private final String name;

	private final String email;

	private final Role role;

	private final boolean enabled;

	private final boolean passwordTemporary;

	private final Instant passwordChangedAt;

	private String passwordHash;

	public CurrentUser(Long id, String name, String email, Role role, boolean enabled, String passwordHash,
			boolean passwordTemporary, Instant passwordChangedAt) {
		this.id = id;
		this.name = name;
		this.email = email;
		this.role = role;
		this.enabled = enabled;
		this.passwordHash = passwordHash;
		this.passwordTemporary = passwordTemporary;
		this.passwordChangedAt = passwordChangedAt;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public Role getRole() {
		return role;
	}

	public boolean isPasswordTemporary() {
		return passwordTemporary;
	}

	public Instant getPasswordChangedAt() {
		return passwordChangedAt;
	}

	@Override
	public String getUsername() {
		return email;
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public boolean isEnabled() {
		return enabled;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority("ROLE_" + role));
	}

	/**
	 * Called by Spring Security after the login: the hash does not stay in the session.
	 */
	@Override
	public void eraseCredentials() {
		passwordHash = null;
	}

}
