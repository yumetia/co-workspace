package com.coworkspace.notification;

import com.coworkspace.auth.event.EmailVerificationRequestedEvent;
import com.coworkspace.common.config.AppProperties;
import com.coworkspace.user.event.AccountApprovedEvent;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envoie les emails liés au compte.
 * Après validation de la transaction uniquement (aucun email pour une inscription qui a échoué),
 * et en arrière-plan (l'utilisateur n'attend pas le serveur SMTP).
 */
@Component
public class AccountEmailListener {

    private static final Logger log = LoggerFactory.getLogger(AccountEmailListener.class);

    private final MailService mailService;
    private final AppProperties properties;

    public AccountEmailListener(MailService mailService, AppProperties properties) {
        this.mailService = mailService;
        this.properties = properties;
    }

    @Async
    @TransactionalEventListener
    public void onEmailVerificationRequested(EmailVerificationRequestedEvent event) {
        String link = properties.frontendUrl() + "/verify-email?token="
                + URLEncoder.encode(event.token(), StandardCharsets.UTF_8);
        send(event.email(), "Confirmez votre adresse email", "verify-email",
                Map.of("firstName", event.firstName(), "link", link));
    }

    @Async
    @TransactionalEventListener
    public void onAccountApproved(AccountApprovedEvent event) {
        send(event.email(), "Votre compte CoWork'Space est validé", "account-approved",
                Map.of("firstName", event.firstName(), "link", properties.frontendUrl() + "/login"));
    }

    private void send(String to, String subject, String template, Map<String, Object> variables) {
        try {
            mailService.send(to, subject, template, variables);
        } catch (MailException e) {
            // Le jeton n'est jamais journalisé : seul le type d'email est indiqué.
            log.error("Échec de l'envoi de l'email « {} » : {}", subject, e.getMessage());
        }
    }
}
