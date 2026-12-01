package com.coworkspace.auth;

import com.coworkspace.auth.dto.AuthResponse;
import com.coworkspace.auth.dto.LoginRequest;
import com.coworkspace.common.exception.AuthenticationFailedException;
import com.coworkspace.common.exception.ForbiddenException;
import com.coworkspace.common.exception.NotFoundException;
import com.coworkspace.user.User;
import com.coworkspace.user.UserRepository;
import com.coworkspace.user.dto.UserResponse;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    static final String INVALID_CREDENTIALS = "Email ou mot de passe incorrect.";
    static final String EMAIL_NOT_VERIFIED = "Veuillez confirmer votre adresse email avant de vous connecter.";
    static final String PENDING_APPROVAL = "Votre compte est en attente de validation par un administrateur.";
    static final String ACCOUNT_DISABLED = "Votre compte a été désactivé. Contactez l'accueil.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /**
     * Hash comparé quand l'email est inconnu : la réponse prend alors le même temps
     * que pour un compte existant, ce qui empêche de deviner les emails inscrits.
     */
    private final String dummyPasswordHash;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyPasswordHash = passwordEncoder.encode("timing-attack-protection");
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Optional<User> found = userRepository.findByEmail(User.normalizeEmail(request.email()));
        String hash = found.map(User::getPasswordHash).orElse(dummyPasswordHash);
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);

        if (found.isEmpty() || !passwordMatches) {
            throw new AuthenticationFailedException(INVALID_CREDENTIALS);
        }
        User user = found.get();
        ensureCanLogIn(user);

        JwtService.IssuedToken token = jwtService.issue(user);
        return new AuthResponse(token.value(), token.expiresAt(), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(Long userId) {
        return userRepository.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
    }

    private static void ensureCanLogIn(User user) {
        switch (user.getStatus()) {
            case ACTIVE -> {
                // connexion autorisée
            }
            case PENDING -> throw new ForbiddenException(user.isEmailVerified() ? PENDING_APPROVAL : EMAIL_NOT_VERIFIED);
            case INACTIVE -> throw new ForbiddenException(ACCOUNT_DISABLED);
        }
    }
}
