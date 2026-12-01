package com.coworkspace.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coworkspace.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** Mot de passe oublié / réinitialisation par email. */
class PasswordResetIntegrationTest extends IntegrationTest {

    private static final String EMAIL = "alice@example.com";
    private static final String NEW_PASSWORD = "Nouveau456";

    @Test
    void resetLinkReplacesThePasswordAndTheOldOneStopsWorking() throws Exception {
        createActiveUser(EMAIL);

        forgotPassword(EMAIL).andExpect(status().isOk());
        resetPassword(emailedToken(EMAIL, "reset-password"), NEW_PASSWORD).andExpect(status().isOk());

        login(EMAIL, PASSWORD).andExpect(status().isUnauthorized());
        login(EMAIL, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void forgotPasswordRevealsNothingAboutUnknownEmails() throws Exception {
        createActiveUser(EMAIL);

        String unknown = forgotPassword("ghost@example.com").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String existing = forgotPassword(EMAIL).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(unknown).isEqualTo(existing);
        verify(mailService, after(500).never())
                .send(org.mockito.ArgumentMatchers.eq("ghost@example.com"), anyString(), anyString(), anyMap());
    }

    @Test
    void emailConfirmationLinkCannotBeUsedToResetThePassword() throws Exception {
        postJson("/api/auth/register", """
                {"email":"%s","password":"%s","firstName":"Alice","lastName":"Martin"}
                """.formatted(EMAIL, PASSWORD)).andExpect(status().isCreated());
        String confirmationToken = emailedToken(EMAIL, "verify-email");

        resetPassword(confirmationToken, NEW_PASSWORD).andExpect(status().isBadRequest());
        verify(mailService, never()).send(anyString(), anyString(), org.mockito.ArgumentMatchers.eq("reset-password"), anyMap());
    }

    private ResultActions forgotPassword(String email) throws Exception {
        return postJson("/api/auth/forgot-password", "{\"email\":\"%s\"}".formatted(email));
    }

    private ResultActions resetPassword(String token, String password) throws Exception {
        return postJson("/api/auth/reset-password", "{\"token\":\"%s\",\"password\":\"%s\"}".formatted(token, password));
    }
}
