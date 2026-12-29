package tn.iit.stages.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.stages.domain.User;

public interface UserRepository extends JpaRepository<User, Long> {

	/**
	 * Expects an email normalized with {@link User#normalizeEmail(String)}.
	 */
	Optional<User> findByEmail(String email);

	boolean existsByEmail(String email);

	boolean existsByEmailAndIdNot(String email, Long id);

	boolean existsByIdAndEnabledTrueAndPasswordChangedAt(Long id, Instant passwordChangedAt);

	List<User> findByEnabledTrueAndPasswordRequestedAtNotNullOrderByPasswordRequestedAt();

}
