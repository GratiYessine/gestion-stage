package tn.iit.stages.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import java.util.Locale;

/**
 * Login and identity data shared by every kind of user. The role comes from the subclass,
 * so it cannot contradict it.
 */
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class User {

	/**
	 * Matches no password: the account exists, but nobody can log in with it yet.
	 */
	public static final String NO_PASSWORD = "!";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String firstName;

	@Column(nullable = false)
	private String lastName;

	@Column(nullable = false, unique = true)
	private String email;

	@Column(nullable = false)
	private String passwordHash;

	@Column(nullable = false)
	private boolean enabled = true;

	protected User() {
	}

	protected User(String firstName, String lastName, String email, String passwordHash) {
		this.firstName = firstName;
		this.lastName = lastName;
		this.email = normalizeEmail(email);
		this.passwordHash = passwordHash;
	}

	/**
	 * Emails are stored in lower case so that they stay unique whatever the case typed.
	 */
	public static String normalizeEmail(String email) {
		return email.strip().toLowerCase(Locale.ROOT);
	}

	public abstract Role role();

	protected void updateAccount(String firstName, String lastName, String email, boolean enabled) {
		this.firstName = firstName;
		this.lastName = lastName;
		this.email = normalizeEmail(email);
		this.enabled = enabled;
	}

	public Long getId() {
		return id;
	}

	public String getFirstName() {
		return firstName;
	}

	public String getLastName() {
		return lastName;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public boolean isEnabled() {
		return enabled;
	}

}
