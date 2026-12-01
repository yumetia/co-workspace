package com.coworkspace.auth;

import com.coworkspace.auth.dto.MessageResponse;
import com.coworkspace.auth.dto.RegisterRequest;
import com.coworkspace.auth.event.EmailVerificationRequestedEvent;
import com.coworkspace.common.exception.ConflictException;
import com.coworkspace.user.User;
import com.coworkspace.user.UserRepository;
import com.coworkspace.user.UserStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Inscription d'un membre et confirmation de son adresse email. */
@Service
public class RegistrationService {

    static final String REGISTERED = "Inscription enregistrée. Consultez vos emails pour confirmer votre adresse.";
    static final String EMAIL_CONFIRMED = "Votre adresse email est confirmée. Un administrateur va valider votre compte.";
    static final String VERIFICATION_SENT =
            "Si un compte en attente de confirmation existe pour cet email, un nouveau lien vient d'être envoyé.";
    static final String EMAIL_ALREADY_USED = "Un compte existe déjà avec cet email.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final ApplicationEventPublisher events;

    public RegistrationService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                               TokenService tokenService, ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.events = events;
    }

    @Transactional
    public MessageResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(User.normalizeEmail(request.email()))) {
            throw new ConflictException(EMAIL_ALREADY_USED);
        }
        User user = userRepository.save(User.register(request.email(), passwordEncoder.encode(request.password()),
                request.firstName(), request.lastName(), request.phone()));
        sendVerificationLink(user);
        return new MessageResponse(REGISTERED);
    }

    @Transactional
    public MessageResponse verifyEmail(String token) {
        User user = tokenService.consume(token, TokenType.EMAIL_VERIFICATION);
        user.confirmEmail();
        return new MessageResponse(EMAIL_CONFIRMED);
    }

    /** Répond toujours la même chose, pour ne pas révéler si un compte existe. */
    @Transactional
    public MessageResponse resendVerification(String email) {
        userRepository.findByEmail(User.normalizeEmail(email))
                .filter(user -> user.getStatus() == UserStatus.PENDING && !user.isEmailVerified())
                .ifPresent(this::sendVerificationLink);
        return new MessageResponse(VERIFICATION_SENT);
    }

    private void sendVerificationLink(User user) {
        String token = tokenService.create(user, TokenType.EMAIL_VERIFICATION);
        events.publishEvent(new EmailVerificationRequestedEvent(user.getEmail(), user.getFirstName(), token));
    }
}
