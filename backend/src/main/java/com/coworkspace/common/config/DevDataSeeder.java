package com.coworkspace.common.config;

import com.coworkspace.user.User;
import com.coworkspace.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crée les comptes de démonstration en développement uniquement (profil "dev").
 * Idempotent : un compte déjà présent n'est pas modifié.
 */
@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);
    private static final String ADMIN_PASSWORD = "Admin123!";
    private static final String MEMBER_PASSWORD = "Member123!";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DevDataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createIfAbsent("admin@coworkspace.local", ADMIN_PASSWORD, "Camille", "Admin", AccountState.ADMIN);
        createIfAbsent("alice@coworkspace.local", MEMBER_PASSWORD, "Alice", "Martin", AccountState.ACTIVE);
        createIfAbsent("bob@coworkspace.local", MEMBER_PASSWORD, "Bob", "Durand", AccountState.ACTIVE);
        createIfAbsent("charlie@coworkspace.local", MEMBER_PASSWORD, "Charlie", "Petit", AccountState.AWAITING_APPROVAL);
    }

    private void createIfAbsent(String email, String password, String firstName, String lastName, AccountState state) {
        if (userRepository.existsByEmail(email)) {
            return;
        }
        User user = User.register(email, passwordEncoder.encode(password), firstName, lastName, null);
        user.confirmEmail();
        if (state != AccountState.AWAITING_APPROVAL) {
            user.approve();
        }
        if (state == AccountState.ADMIN) {
            user.promoteToAdmin();
        }
        userRepository.save(user);
        log.info("Compte de démonstration créé : {}", email);
    }

    private enum AccountState {
        ADMIN,
        ACTIVE,
        AWAITING_APPROVAL
    }
}
