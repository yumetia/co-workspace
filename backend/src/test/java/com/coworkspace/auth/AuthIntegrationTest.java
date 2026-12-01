package com.coworkspace.auth;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coworkspace.support.IntegrationTest;
import com.coworkspace.user.User;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

/** Connexion et contrôle du jeton à chaque requête. */
class AuthIntegrationTest extends IntegrationTest {

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void activeUserCanLogInAndReadOwnProfile() throws Exception {
        createActiveUser("alice@example.com");

        mockMvc.perform(get("/api/auth/me").header("Authorization", bearer(tokenFor("alice@example.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.role").value("MEMBER"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.emailVerified").value(true))
                .andExpect(jsonPath("$.createdAt", notNullValue()))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void emailIsAcceptedWithSurroundingSpacesAndAnyCase() throws Exception {
        createActiveUser("alice@example.com");

        login("  ALICE@Example.com ", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("alice@example.com"));
    }

    @Test
    void wrongPasswordReturns401WithMessage() throws Exception {
        createActiveUser("alice@example.com");

        login("alice@example.com", "Wrong1234")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(AuthService.INVALID_CREDENTIALS));
    }

    @Test
    void invalidBodyReturns400WithFieldErrors() throws Exception {
        postJson("/api/auth/login", "{\"email\":\"not-an-email\",\"password\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").value("L'email n'est pas valide."))
                .andExpect(jsonPath("$.errors.password").value("Le mot de passe est obligatoire."));
    }

    @Test
    void meRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void validlySignedTokenClaimingAdminRoleDoesNotGrantAdminAccess() throws Exception {
        User member = createActiveUser("alice@example.com");
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(member.getId()))
                .claim("role", "ADMIN")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(600))
                .build();
        String forgedToken = jwtEncoder
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        mockMvc.perform(get("/api/admin/users").header("Authorization", bearer(forgedToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void tokenOfDeactivatedAccountIsRejectedImmediately() throws Exception {
        User user = createActiveUser("alice@example.com");
        String token = tokenFor("alice@example.com");

        user.deactivate();
        userRepository.save(user);

        mockMvc.perform(get("/api/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isUnauthorized());
    }
}
