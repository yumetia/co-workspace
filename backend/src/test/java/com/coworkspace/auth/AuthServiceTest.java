package com.coworkspace.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coworkspace.auth.dto.AuthResponse;
import com.coworkspace.auth.dto.LoginRequest;
import com.coworkspace.common.exception.AuthenticationFailedException;
import com.coworkspace.common.exception.ForbiddenException;
import com.coworkspace.user.User;
import com.coworkspace.user.UserRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private static final String EMAIL = "alice@example.com";
    private static final String PASSWORD = "Secret123";

    // Coût BCrypt réduit pour garder des tests rapides
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final JwtService jwtService = mock(JwtService.class);
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
        when(jwtService.issue(any())).thenReturn(new JwtService.IssuedToken("jwt", Instant.parse("2030-01-01T00:00:00Z")));
    }

    private User givenUser(boolean emailVerified, boolean approved) {
        User user = User.register(EMAIL, passwordEncoder.encode(PASSWORD), "Alice", "Martin", null);
        if (emailVerified) {
            user.confirmEmail();
        }
        if (approved) {
            user.approve();
        }
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void activeUserGetsTokenWhateverTheEmailCase() {
        givenUser(true, true);

        AuthResponse response = authService.login(new LoginRequest(" ALICE@example.com ", PASSWORD));

        assertThat(response.token()).isEqualTo("jwt");
        assertThat(response.user().email()).isEqualTo(EMAIL);
    }

    @Test
    void wrongPasswordIsRejected() {
        givenUser(true, true);

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, "Wrong1234")))
                .isInstanceOf(AuthenticationFailedException.class)
                .hasMessage(AuthService.INVALID_CREDENTIALS);
        verify(jwtService, never()).issue(any());
    }

    @Test
    void unknownEmailGetsSameMessageAsWrongPassword() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("ghost@example.com", PASSWORD)))
                .isInstanceOf(AuthenticationFailedException.class)
                .hasMessage(AuthService.INVALID_CREDENTIALS);
    }

    @Test
    void unconfirmedEmailIsRejectedWithSpecificMessage() {
        givenUser(false, false);

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(AuthService.EMAIL_NOT_VERIFIED);
    }

    @Test
    void accountAwaitingApprovalIsRejectedWithSpecificMessage() {
        givenUser(true, false);

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(AuthService.PENDING_APPROVAL);
    }

    @Test
    void deactivatedAccountIsRejected() {
        givenUser(true, true).deactivate();

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage(AuthService.ACCOUNT_DISABLED);
    }

    @Test
    void statusIsNotRevealedWhenPasswordIsWrong() {
        givenUser(false, false);

        assertThatThrownBy(() -> authService.login(new LoginRequest(EMAIL, "Wrong1234")))
                .isInstanceOf(AuthenticationFailedException.class);
    }
}
