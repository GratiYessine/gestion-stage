package tn.iit.stages.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import tn.iit.stages.TestData;
import tn.iit.stages.domain.Administrator;
import tn.iit.stages.domain.PasswordState;
import tn.iit.stages.domain.Role;
import tn.iit.stages.domain.Student;
import tn.iit.stages.dto.CurrentUser;
import tn.iit.stages.dto.PasswordForm;
import tn.iit.stages.dto.PasswordRequest;
import tn.iit.stages.dto.PasswordRequestForm;
import tn.iit.stages.exception.BusinessRule;
import tn.iit.stages.exception.BusinessRuleException;
import tn.iit.stages.exception.ResourceNotFoundException;
import tn.iit.stages.repository.AdministratorRepository;

@ServiceRulesTest
class AccountServiceTests {

	private static final String EMAIL = "s1@etudiant.test";

	@Autowired
	private AccountService accounts;

	@Autowired
	private PeopleService people;

	@Autowired
	private DashboardService dashboards;

	@Autowired
	private AdministratorRepository administrators;

	@Autowired
	private PasswordEncoder encoder;

	@Autowired
	private TestEntityManager entityManager;

	private Long studentId;

	@BeforeEach
	void saveStudent() {
		studentId = entityManager.persist(TestData.student("s1")).getId();
	}

	@Test
	void accountWithoutPasswordIsUnknownToTheLogin() {
		assertThat(accounts.passwordState(studentId)).isEqualTo(PasswordState.NONE);
		assertUnknown(EMAIL);
	}

	@Test
	void accountIsFoundWhateverTheCaseOfTheEmail() {
		people.resetStudentPassword(studentId);
		CurrentUser user = accounts.loadUserByUsername(" S1@Etudiant.TEST ");

		assertThat(user.getId()).isEqualTo(studentId);
		assertThat(user.getRole()).isEqualTo(Role.STUDENT);
		assertThat(user.getAuthorities()).extracting("authority").containsExactly("ROLE_STUDENT");
		assertUnknown("inconnu@etudiant.test");
	}

	@Test
	void temporaryPasswordIsRandomAndStoredAsAHash() {
		String first = people.resetStudentPassword(studentId);
		String second = people.resetStudentPassword(studentId);
		reload();

		CurrentUser user = accounts.loadUserByUsername(EMAIL);
		assertThat(second).matches("([a-km-np-z2-9]{4}-){3}[a-km-np-z2-9]{4}").isNotEqualTo(first);
		assertThat(user.getPassword()).startsWith("$2").doesNotContain(second);
		assertThat(encoder.matches(second, user.getPassword())).isTrue();
		assertThat(encoder.matches(first, user.getPassword())).isFalse();
		assertThat(user.isPasswordTemporary()).isTrue();
	}

	@Test
	void passwordIsResetOnlyThroughTheRightKindOfAccount() {
		assertThatExceptionOfType(ResourceNotFoundException.class)
			.isThrownBy(() -> people.resetTeacherPassword(studentId));
	}

	@Test
	void ownerReplacesTheTemporaryPassword() {
		String temporary = people.resetStudentPassword(studentId);

		refused(BusinessRule.WRONG_PASSWORD, form("autre mot de passe", "une nouvelle phrase"));
		refused(BusinessRule.SAME_PASSWORD, form(temporary, temporary));
		accounts.changePassword(studentId, form(temporary, " une nouvelle phrase "));
		reload();

		CurrentUser user = accounts.loadUserByUsername(EMAIL);
		assertThat(accounts.passwordState(studentId)).isEqualTo(PasswordState.CHOSEN);
		assertThat(encoder.matches(" une nouvelle phrase ", user.getPassword())).isTrue();
		assertThat(encoder.matches("une nouvelle phrase", user.getPassword())).isFalse();
	}

	@Test
	void sessionIsValidWhileTheAccountIsEnabledWithTheSamePassword() {
		people.resetStudentPassword(studentId);
		reload();
		CurrentUser user = accounts.loadUserByUsername(EMAIL);
		assertThat(accounts.isStillValid(user)).isTrue();

		entityManager.find(Student.class, studentId).choosePassword("autre", ServiceRulesTest.NOW.plusSeconds(1));
		assertThat(accounts.isStillValid(user)).isFalse();

		reload();
		CurrentUser again = accounts.loadUserByUsername(EMAIL);
		assertThat(accounts.isStillValid(again)).isTrue();
		entityManager.find(Student.class, studentId).update("A", "B", EMAIL, "N-s1", "Réseaux", false);
		assertThat(accounts.isStillValid(again)).isFalse();
	}

	@Test
	void firstAdministratorIsCreatedOnlyOnce() {
		accounts.createFirstAdministrator("Admin@IIT.test", "provisoire");
		accounts.createFirstAdministrator("autre@iit.test", "provisoire");

		assertThat(administrators.findAll()).singleElement().satisfies(administrator -> {
			assertThat(administrator.getEmail()).isEqualTo("admin@iit.test");
			assertThat(administrator.passwordState()).isEqualTo(PasswordState.TEMPORARY);
		});
	}

	@Test
	void firstPasswordNeverReplacesAnother() {
		accounts.setFirstPassword(EMAIL, "premier mot de passe");
		accounts.setFirstPassword(EMAIL, "second mot de passe");

		assertThat(encoder.matches("premier mot de passe", accounts.loadUserByUsername(EMAIL).getPassword())).isTrue();
	}

	@Test
	void requestIsShownToTheAdministrationUntilItIsHandled() {
		accounts.requestPassword(new PasswordRequestForm(" S1@Etudiant.TEST "));
		reload();
		assertThat(dashboards.forAdministrator().passwordRequests()).singleElement().satisfies(request -> {
			assertThat(request.userId()).isEqualTo(studentId);
			assertThat(request.email()).isEqualTo(EMAIL);
			assertThat(request.role()).isEqualTo(Role.STUDENT);
		});

		accounts.dismissPasswordRequest(studentId);
		reload();
		assertThat(dashboards.forAdministrator().passwordRequests()).isEmpty();

		accounts.requestPassword(new PasswordRequestForm(EMAIL));
		people.resetStudentPassword(studentId);
		reload();
		assertThat(dashboards.forAdministrator().passwordRequests()).isEmpty();
	}

	@Test
	void requestDoesNotChangeThePassword() {
		String password = people.resetStudentPassword(studentId);
		accounts.requestPassword(new PasswordRequestForm(EMAIL));
		reload();

		assertThat(encoder.matches(password, accounts.loadUserByUsername(EMAIL).getPassword())).isTrue();
	}

	@Test
	void requestIsIgnoredForAccountsTheAdministrationCannotHelp() {
		entityManager.persist(new Administrator("A", "B", "admin@iit.test"));
		Student disabled = entityManager.persist(TestData.student("s2"));
		disabled.update("A", "B", "s2@etudiant.test", "N-s2", "Réseaux", false);

		for (String email : new String[] { "admin@iit.test", "s2@etudiant.test", "inconnu@etudiant.test" }) {
			accounts.requestPassword(new PasswordRequestForm(email));
		}
		reload();
		assertThat(dashboards.forAdministrator().passwordRequests()).extracting(PasswordRequest::email).isEmpty();
	}

	private void assertUnknown(String email) {
		assertThatExceptionOfType(UsernameNotFoundException.class)
			.isThrownBy(() -> accounts.loadUserByUsername(email));
	}

	private void refused(BusinessRule rule, PasswordForm form) {
		assertThatExceptionOfType(BusinessRuleException.class)
			.isThrownBy(() -> accounts.changePassword(studentId, form))
			.extracting(BusinessRuleException::getRule)
			.isEqualTo(rule);
	}

	private static PasswordForm form(String current, String chosen) {
		return new PasswordForm(current, chosen, chosen);
	}

	private void reload() {
		entityManager.flush();
		entityManager.clear();
	}

}
