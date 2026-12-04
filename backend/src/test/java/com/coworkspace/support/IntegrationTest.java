package com.coworkspace.support;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coworkspace.TestcontainersConfiguration;
import com.coworkspace.notification.MailService;
import com.coworkspace.user.User;
import com.coworkspace.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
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
 * Base des tests d'intégration : vraie base PostgreSQL (Testcontainers), appels HTTP via MockMvc,
 * emails interceptés. Toutes les classes partagent le même contexte Spring et le même conteneur.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTest {

    protected static final String PASSWORD = "Secret123";
    private static final long MAIL_TIMEOUT_MS = 5_000;

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected JdbcTemplate jdbc;

    @MockitoBean
    protected MailService mailService;

    @BeforeEach
    void cleanDatabase() {
        // Les réservations référencent les membres sans suppression en cascade : on les efface d'abord.
        jdbc.update("DELETE FROM reservations");
        jdbc.update("DELETE FROM reservation_series");
        userRepository.deleteAll();
    }

    protected User createActiveUser(String email) {
        User user = User.register(email, passwordEncoder.encode(PASSWORD), "Alice", "Martin", null);
        user.confirmEmail();
        user.approve();
        return userRepository.save(user);
    }

    protected User createAdmin(String email) {
        User admin = User.register(email, passwordEncoder.encode(PASSWORD), "Ada", "Admin", null);
        admin.confirmEmail();
        admin.approve();
        admin.promoteToAdmin();
        return userRepository.save(admin);
    }

    protected ResultActions postJson(String url, String json) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions login(String email, String password) throws Exception {
        return postJson("/api/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    /** Se connecte avec {@link #PASSWORD} et renvoie le jeton JWT. */
    protected String tokenFor(String email) throws Exception {
        String body = login(email, PASSWORD).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    /** Jeton contenu dans le dernier lien envoyé par email à cette adresse avec ce modèle. */
    protected String emailedToken(String to, String template) {
        return emailedToken(to, template, 1);
    }

    /**
     * Attend que {@code count} emails de ce modèle soient partis (l'envoi est asynchrone),
     * puis renvoie le jeton du dernier. Sans cette attente, on pourrait relire le jeton d'un email précédent.
     */
    @SuppressWarnings("unchecked")
    protected String emailedToken(String to, String template, int count) {
        ArgumentCaptor<Map<String, Object>> variables = ArgumentCaptor.forClass(Map.class);
        verify(mailService, timeout(MAIL_TIMEOUT_MS).atLeast(count))
                .send(eq(to), anyString(), eq(template), variables.capture());
        String link = (String) variables.getValue().get("link");
        return link.substring(link.indexOf("token=") + "token=".length());
    }
}
