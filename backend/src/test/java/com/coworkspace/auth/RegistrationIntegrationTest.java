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

import com.coworkspace.TestcontainersConfiguration;
import com.coworkspace.notification.MailService;
import com.coworkspace.user.User;
import com.coworkspace.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Parcours d'inscription du sujet : inscription → confirmation de l'email → validation admin → connexion.
 * Les emails sont interceptés (MailService simulé) pour récupérer les liens envoyés.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class RegistrationIntegrationTest {

    private static final String EMAIL = "nina@example.com";
    private static final String PASSWORD = "Secret123";
    private static final long MAIL_TIMEOUT_MS = 5_000;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private MailService mailService;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void newMemberCanLogInOnlyAfterEmailConfirmationAndAdminApproval() throws Exception {
        register(EMAIL).andExpect(status().isCreated());
        String token = lastVerificationToken(EMAIL);
        assertThat(storedTokenHashes()).as("le jeton n'est jamais stocké en clair").doesNotContain(token);

        login(EMAIL).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(AuthService.EMAIL_NOT_VERIFIED));

        verifyEmail(token).andExpect(status().isOk());
        login(EMAIL).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(AuthService.PENDING_APPROVAL));

        Long memberId = userRepository.findByEmail(EMAIL).orElseThrow().getId();
        mockMvc.perform(post("/api/admin/users/{id}/approve", memberId)
                        .header("Authorization", "Bearer " + adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        verify(mailService, timeout(MAIL_TIMEOUT_MS)).send(eq(EMAIL), anyString(), eq("account-approved"), anyMap());

        login(EMAIL).andExpect(status().isOk());
    }

    @Test
    void verificationLinkCanBeUsedOnlyOnce() throws Exception {
        register(EMAIL);
        String token = lastVerificationToken(EMAIL);

        verifyEmail(token).andExpect(status().isOk());
        verifyEmail(token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(TokenService.INVALID_LINK));
    }

    @Test
    void expiredVerificationLinkIsRejected() throws Exception {
        register(EMAIL);
        String token = lastVerificationToken(EMAIL);
        jdbc.update("UPDATE user_tokens SET expires_at = now() - interval '1 minute'");

        verifyEmail(token).andExpect(status().isBadRequest());
    }

    @Test
    void resendingTheLinkInvalidatesThePreviousOne() throws Exception {
        register(EMAIL);
        String firstToken = lastVerificationToken(EMAIL);

        resendVerification(EMAIL).andExpect(status().isOk());
        String secondToken = lastVerificationToken(EMAIL);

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
        verifyEmail(lastVerificationToken(EMAIL));

        String unknown = resendVerification("ghost@example.com").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String confirmed = resendVerification(EMAIL).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(unknown).isEqualTo(confirmed);
        verify(mailService, after(500).never()).send(eq("ghost@example.com"), anyString(), anyString(), anyMap());
        verify(mailService, timeout(MAIL_TIMEOUT_MS).times(1)).send(eq(EMAIL), anyString(), eq("verify-email"), anyMap());
    }

    @Test
    void passwordWithoutDigitIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"nina@example.com","password":"onlyletters",
                                 "firstName":"Nina","lastName":"Roux"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
        verify(mailService, never()).send(anyString(), anyString(), anyString(), anyMap());
    }

    // --- Outils ---

    private ResultActions register(String email) throws Exception {
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s","firstName":"Nina","lastName":"Roux","phone":"06 12 34 56 78"}
                        """.formatted(email, PASSWORD)));
    }

    private ResultActions login(String email) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)));
    }

    private ResultActions verifyEmail(String token) throws Exception {
        return mockMvc.perform(post("/api/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"%s\"}".formatted(token)));
    }

    private ResultActions resendVerification(String email) throws Exception {
        return mockMvc.perform(post("/api/auth/resend-verification")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"%s\"}".formatted(email)));
    }

    /** Récupère le jeton du dernier lien de confirmation « envoyé » par email. */
    @SuppressWarnings("unchecked")
    private String lastVerificationToken(String email) {
        ArgumentCaptor<Map<String, Object>> variables = ArgumentCaptor.forClass(Map.class);
        verify(mailService, timeout(MAIL_TIMEOUT_MS).atLeastOnce())
                .send(eq(email), anyString(), eq("verify-email"), variables.capture());
        String link = (String) variables.getValue().get("link");
        return link.substring(link.indexOf("token=") + "token=".length());
    }

    private java.util.List<String> storedTokenHashes() {
        return jdbc.queryForList("SELECT token_hash FROM user_tokens", String.class);
    }

    private String adminToken() throws Exception {
        User admin = User.register("admin@example.com", passwordEncoder.encode(PASSWORD), "Ada", "Admin", null);
        admin.confirmEmail();
        admin.approve();
        admin.promoteToAdmin();
        userRepository.save(admin);
        String body = login("admin@example.com").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
