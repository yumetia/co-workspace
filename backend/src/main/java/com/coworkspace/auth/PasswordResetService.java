package com.coworkspace.auth;

import com.coworkspace.auth.dto.MessageResponse;
import com.coworkspace.auth.event.PasswordResetRequestedEvent;
import com.coworkspace.user.User;
import com.coworkspace.user.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Mot de passe oublié : envoi d'un lien par email, puis choix d'un nouveau mot de passe. */
@Service
public class PasswordResetService {

    static final String RESET_LINK_SENT =
            "Si un compte existe pour cet email, un lien de réinitialisation vient d'être envoyé.";
    static final String PASSWORD_CHANGED = "Votre mot de passe a été modifié. Vous pouvez vous connecter.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final ApplicationEventPublisher events;

    public PasswordResetService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                                TokenService tokenService, ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.events = events;
    }

    /** Répond toujours la même chose, pour ne pas révéler si un compte existe. */
    @Transactional
    public MessageResponse requestReset(String email) {
        userRepository.findByEmail(User.normalizeEmail(email)).ifPresent(user -> {
            String token = tokenService.create(user, TokenType.PASSWORD_RESET);
            events.publishEvent(new PasswordResetRequestedEvent(user.getEmail(), user.getFirstName(), token));
        });
        return new MessageResponse(RESET_LINK_SENT);
    }

    @Transactional
    public MessageResponse resetPassword(String token, String newPassword) {
        User user = tokenService.consume(token, TokenType.PASSWORD_RESET);
        user.changePassword(passwordEncoder.encode(newPassword));
        return new MessageResponse(PASSWORD_CHANGED);
    }
}
