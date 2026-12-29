package tn.iit.stages.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
	private String passwordHash = NO_PASSWORD;

	@Column(nullable = false)
	private boolean passwordTemporary;

	/** Null as long as the account has no password. */
	private Instant passwordChangedAt;

	/** Null unless the owner reported a forgotten password, still to be replaced. */
	private Instant passwordRequestedAt;

	@Column(nullable = false)
	private boolean enabled = true;

	protected User() {
	}

	protected User(String firstName, String lastName, String email) {
		this.firstName = firstName;
		this.lastName = lastName;
		this.email = normalizeEmail(email);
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

	/**
	 * Password given by the administration, to be replaced by its owner.
	 */
	public void giveTemporaryPassword(String hash, Instant at) {
		setPassword(hash, true, at);
	}

	public void choosePassword(String hash, Instant at) {
		setPassword(hash, false, at);
	}

	private void setPassword(String hash, boolean temporary, Instant at) {
		this.passwordHash = hash;
		this.passwordTemporary = temporary;
		// Precision of the database, so that the value read later is equal
		this.passwordChangedAt = at.truncatedTo(ChronoUnit.MICROS);
		this.passwordRequestedAt = null;
	}

	/**
	 * Asks the administration for a new password. The current one still works, since
	 * anybody can send this request. Asking again keeps the first date.
	 */
	public void requestPassword(Instant at) {
		if (passwordRequestedAt == null) {
			this.passwordRequestedAt = at.truncatedTo(ChronoUnit.MICROS);
		}
	}

	public void dismissPasswordRequest() {
		this.passwordRequestedAt = null;
	}

	public PasswordState passwordState() {
		if (passwordChangedAt == null) {
			return PasswordState.NONE;
		}
		return passwordTemporary ? PasswordState.TEMPORARY : PasswordState.CHOSEN;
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

	public boolean isPasswordTemporary() {
		return passwordTemporary;
	}

	public Instant getPasswordChangedAt() {
		return passwordChangedAt;
	}

	public Instant getPasswordRequestedAt() {
		return passwordRequestedAt;
	}

	public boolean isEnabled() {
		return enabled;
	}

}
