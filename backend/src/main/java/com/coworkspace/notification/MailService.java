package com.coworkspace.notification;

import com.coworkspace.common.config.AppProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

/**
 * Envoie un email HTML construit à partir d'un modèle Thymeleaf de {@code templates/mail/}.
 * Les variables sont échappées par Thymeleaf : un nom saisi par l'utilisateur ne peut pas injecter de HTML.
 */
@Service
public class MailService {

    private static final String SENDER_NAME = "CoWork'Space";

    private final JavaMailSender mailSender;
    private final ITemplateEngine templateEngine;
    private final AppProperties properties;

    public MailService(JavaMailSender mailSender, ITemplateEngine templateEngine, AppProperties properties) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.properties = properties;
    }

    public void send(String to, String subject, String template, Map<String, Object> variables) {
        Context context = new Context(Locale.FRENCH, variables);
        context.setVariable("subject", subject);
        String html = templateEngine.process("mail/" + template, context);

        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setFrom(properties.mailFrom(), SENDER_NAME);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
        } catch (MessagingException | UnsupportedEncodingException e) {
            throw new MailPreparationException("Impossible de préparer l'email « " + subject + " »", e);
        }
        mailSender.send(message);
    }
}
