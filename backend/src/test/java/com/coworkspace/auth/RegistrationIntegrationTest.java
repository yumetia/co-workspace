package com.coworkspace.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coworkspace.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** Parcours d'inscription du sujet : inscription → confirmation de l'email → validation admin → connexion. */
class RegistrationIntegrationTest extends IntegrationTest {

    private static final String EMAIL = "nina@example.com";
    private static final String VERIFY_TEMPLATE = "verify-email";

    @Test
    void newMemberCanLogInOnlyAfterEmailConfirmationAndAdminApproval() throws Exception {
        register(EMAIL).andExpect(status().isCreated());
        String token = emailedToken(EMAIL, VERIFY_TEMPLATE);
        assertThat(jdbc.queryForList("SELECT token_hash FROM user_tokens", String.class))
                .as("le jeton n'est jamais stocké en clair")
                .doesNotContain(token);

        login(EMAIL, PASSWORD).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(AuthService.EMAIL_NOT_VERIFIED));

        verifyEmail(token).andExpect(status().isOk());
        login(EMAIL, PASSWORD).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(AuthService.PENDING_APPROVAL));

        createAdmin("admin@example.com");
        Long memberId = userRepository.findByEmail(EMAIL).orElseThrow().getId();
        mockMvc.perform(post("/api/admin/users/{id}/approve", memberId)
                        .header("Authorization", bearer(tokenFor("admin@example.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        verify(mailService, timeout(5_000)).send(eq(EMAIL), anyString(), eq("account-approved"), anyMap());

        login(EMAIL, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void verificationLinkCanBeUsedOnlyOnce() throws Exception {
        register(EMAIL);
        String token = emailedToken(EMAIL, VERIFY_TEMPLATE);

        verifyEmail(token).andExpect(status().isOk());
        verifyEmail(token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(TokenService.INVALID_LINK));
    }

    @Test
    void expiredVerificationLinkIsRejected() throws Exception {
        register(EMAIL);
        String token = emailedToken(EMAIL, VERIFY_TEMPLATE);
        jdbc.update("UPDATE user_tokens SET expires_at = now() - interval '1 minute'");

        verifyEmail(token).andExpect(status().isBadRequest());
    }

    @Test
    void resendingTheLinkInvalidatesThePreviousOne() throws Exception {
        register(EMAIL);
        String firstToken = emailedToken(EMAIL, VERIFY_TEMPLATE);

        postJson("/api/auth/resend-verification", "{\"email\":\"%s\"}".formatted(EMAIL)).andExpect(status().isOk());
        String secondToken = emailedToken(EMAIL, VERIFY_TEMPLATE, 2);

        verifyEmail(firstToken).andExpect(status().isBadRequest());
        verifyEmail(secondToken).andExpect(status().isOk());
    }

    @Test
    void emailAlreadyUsedIsRejectedWhateverTheCase() throws Exception {
        register(EMAIL).andExpect(status().isCreated());

        register("  NINA@Example.com ").andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(RegistrationService.EMAIL_ALREADY_USED));
    }

    @Test
    void resendRevealsNothingAboutUnknownOrAlreadyConfirmedAccounts() throws Exception {
        register(EMAIL);
        verifyEmail(emailedToken(EMAIL, VERIFY_TEMPLATE));

        String unknown = postJson("/api/auth/resend-verification", "{\"email\":\"ghost@example.com\"}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String confirmed = postJson("/api/auth/resend-verification", "{\"email\":\"%s\"}".formatted(EMAIL))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat(unknown).isEqualTo(confirmed);
        verify(mailService, after(500).never()).send(eq("ghost@example.com"), anyString(), anyString(), anyMap());
        verify(mailService, timeout(5_000).times(1)).send(eq(EMAIL), anyString(), eq(VERIFY_TEMPLATE), anyMap());
    }

    @Test
    void passwordWithoutDigitIsRejected() throws Exception {
        postJson("/api/auth/register", """
                {"email":"nina@example.com","password":"onlyletters","firstName":"Nina","lastName":"Roux"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
        verify(mailService, never()).send(anyString(), anyString(), anyString(), anyMap());
    }

    private ResultActions register(String email) throws Exception {
        return postJson("/api/auth/register", """
                {"email":"%s","password":"%s","firstName":"Nina","lastName":"Roux","phone":"06 12 34 56 78"}
                """.formatted(email, PASSWORD));
    }

    private ResultActions verifyEmail(String token) throws Exception {
        return postJson("/api/auth/verify-email", "{\"token\":\"%s\"}".formatted(token));
    }
}
