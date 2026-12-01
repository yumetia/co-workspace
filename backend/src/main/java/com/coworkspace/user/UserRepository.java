package com.coworkspace.user;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    /** L'email doit être normalisé avec {@link User#normalizeEmail(String)}. */
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findAllByStatusOrderByCreatedAtAsc(UserStatus status);

    List<User> findAllByOrderByCreatedAtDesc();
}
