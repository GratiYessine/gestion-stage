package tn.iit.stages.service;

import static tn.iit.stages.exception.BusinessRuleException.require;

import java.security.SecureRandom;
import java.time.Clock;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.stages.domain.Administrator;
import tn.iit.stages.domain.PasswordState;
import tn.iit.stages.domain.Role;
import tn.iit.stages.domain.User;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.dto.PasswordForm;
import tn.iit.stages.dto.PasswordRequestForm;
import tn.iit.stages.exception.BusinessRule;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.repository.AdministratorRepository;
import tn.iit.stages.repository.UserRepository;

/**
 * Login and passwords. Only hashes are stored: a lost password is replaced, never read
 * again.
 */
@Service
@Transactional
public class AccountService implements UserDetailsService {

	/**
	 * No character that can be mistaken for another one, such as 0 and o, or 1 and l.
	 */
	private static final String READABLE = "abcdefghjkmnpqrstuvwxyz23456789";

	private static final int GROUPS = 4;

	private static final int GROUP_LENGTH = 4;

	private final SecureRandom random = new SecureRandom();

	private final UserRepository users;

	private final AdministratorRepository administrators;

	private final PasswordEncoder passwords;

	private final Clock clock;

	AccountService(UserRepository users, AdministratorRepository administrators, PasswordEncoder passwords,
			Clock clock) {
		this.users = users;
		this.administrators = administrators;
		this.passwords = passwords;
		this.clock = clock;
	}

	/**
	 * Called by Spring Security with the email typed in the login page. An account without
	 * password is unknown here, so that the answer takes as long as for any wrong email.
	 */
	@Override
	@Transactional(readOnly = true)
	public CurrentUser loadUserByUsername(String email) {
		return users.findByEmail(User.normalizeEmail(email))
			.filter(user -> user.passwordState() != PasswordState.NONE)
			.map(user -> new CurrentUser(user.getId(), InternshipMapper.fullName(user), user.getEmail(), user.role(),
					user.isEnabled(), user.getPasswordHash(), user.isPasswordTemporary(), user.getPasswordChangedAt()))
			.orElseThrow(() -> new UsernameNotFoundException("Unknown email"));
	}

	/**
	 * False when the account was disabled or deleted, or its password changed, since the
	 * login.
	 */
	@Transactional(readOnly = true)
	public boolean isStillValid(CurrentUser user) {
		return users.existsByIdAndEnabledTrueAndPasswordChangedAt(user.getId(), user.getPasswordChangedAt());
	}

	@Transactional(readOnly = true)
	public PasswordState passwordState(Long userId) {
		return find(userId).passwordState();
	}

	public void changePassword(Long userId, PasswordForm form) {
		User user = find(userId);
		require(passwords.matches(form.currentPassword(), user.getPasswordHash()), BusinessRule.WRONG_PASSWORD);
		require(!form.newPassword().equals(form.currentPassword()), BusinessRule.SAME_PASSWORD);
		user.choosePassword(passwords.encode(form.newPassword()), clock.instant());
	}

	/**
	 * Tells the administration that the owner of this email forgot their password. An
	 * unknown email is ignored in silence, so that nobody can find out who has an account.
	 * Administrators are ignored too: no page can give them a password.
	 */
	public void requestPassword(PasswordRequestForm form) {
		users.findByEmail(User.normalizeEmail(form.email()))
			.filter(user -> user.isEnabled() && user.role() != Role.ADMIN)
			.ifPresent(user -> user.requestPassword(clock.instant()));
	}

	public void dismissPasswordRequest(Long userId) {
		find(userId).dismissPasswordRequest();
	}

	/**
	 * Replaces the password of the user.
	 * @return the temporary password, which cannot be read again later
	 */
	public String issueTemporaryPassword(User user) {
		String password = readablePassword();
		user.giveTemporaryPassword(passwords.encode(password), clock.instant());
		return password;
	}

	/**
	 * Creates an administrator if the database has none. The password must be replaced at
	 * the first login.
	 */
	public void createFirstAdministrator(String email, String password) {
		if (administrators.count() == 0) {
			Administrator administrator = new Administrator("Administrateur", "Principal", email);
			administrator.giveTemporaryPassword(passwords.encode(password), clock.instant());
			administrators.save(administrator);
		}
	}

	/**
	 * Gives a password to an account that has none. Does nothing otherwise.
	 */
	public void setFirstPassword(String email, String password) {
		users.findByEmail(User.normalizeEmail(email))
			.filter(user -> user.passwordState() == PasswordState.NONE)
			.ifPresent(user -> user.choosePassword(passwords.encode(password), clock.instant()));
	}

	private String readablePassword() {
		StringBuilder password = new StringBuilder();
		for (int i = 0; i < GROUPS * GROUP_LENGTH; i++) {
			if (i > 0 && i % GROUP_LENGTH == 0) {
				password.append('-');
			}
			password.append(READABLE.charAt(random.nextInt(READABLE.length())));
		}
		return password.toString();
	}

	private User find(Long id) {
		return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User " + id));
	}

}
