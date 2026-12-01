package com.coworkspace.auth;

import com.coworkspace.common.config.AppProperties;
import com.coworkspace.common.exception.BusinessException;
import com.coworkspace.user.User;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Crée et consomme les jetons à usage unique des liens envoyés par email. */
@Service
public class TokenService {

    static final String INVALID_LINK = "Ce lien est invalide ou a expiré.";
    private static final int TOKEN_BYTES = 32;

    private final UserTokenRepository tokenRepository;
    private final AppProperties properties;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public TokenService(UserTokenRepository tokenRepository, AppProperties properties, Clock clock) {
        this.tokenRepository = tokenRepository;
        this.properties = properties;
        this.clock = clock;
    }

    /** Crée un nouveau jeton (les précédents du même type deviennent invalides) et renvoie sa valeur en clair. */
    @Transactional
    public String create(User user, TokenType type) {
        Instant now = clock.instant();
        tokenRepository.invalidateActiveTokens(user.getId(), type, now);

        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        tokenRepository.save(new UserToken(user, hash(rawToken), type, now.plus(validity(type))));
        return rawToken;
    }

    /** Vérifie le jeton, le marque comme utilisé et renvoie son propriétaire. */
    @Transactional
    public User consume(String rawToken, TokenType type) {
        Instant now = clock.instant();
        UserToken token = tokenRepository.findByTokenHashAndType(hash(rawToken), type)
                .filter(candidate -> candidate.isUsable(now))
                .orElseThrow(() -> new BusinessException(INVALID_LINK));
        token.markUsed(now);
        return token.getUser();
    }

    private Duration validity(TokenType type) {
        return switch (type) {
            case EMAIL_VERIFICATION -> properties.tokens().emailVerificationValidity();
            case PASSWORD_RESET -> properties.tokens().passwordResetValidity();
        };
    }

    static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
