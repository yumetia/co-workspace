package com.coworkspace.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coworkspace.common.config.AppProperties;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.time.Duration;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/** Vérifie les vrais modèles d'email : lien présent, données de l'utilisateur échappées. */
class MailServiceTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final MailService mailService = new MailService(mailSender, templateEngine(), properties());

    @Test
    void verificationEmailContainsLinkAndEscapesUserInput() throws Exception {
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        String link = "http://localhost:5173/verify-email?token=abc123";

        mailService.send("nina@example.com", "Confirmez votre adresse email", "verify-email",
                Map.of("firstName", "<script>alert(1)</script>", "link", link));

        ArgumentCaptor<MimeMessage> sent = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(sent.capture());
        MimeMessage message = sent.getValue();
        String html = (String) message.getContent();

        assertThat(message.getAllRecipients()).containsExactly(new InternetAddress("nina@example.com"));
        assertThat(html).contains("href=\"" + link + "\"");
        assertThat(html).doesNotContain("<script>").contains("&lt;script&gt;");
    }

    private static SpringTemplateEngine templateEngine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }

    private static AppProperties properties() {
        return new AppProperties("http://localhost:5173", "no-reply@coworkspace.local", "Europe/Paris", "target/test-uploads",
                new AppProperties.Jwt("unused-secret-unused-secret-unused-secret", Duration.ofHours(8)),
                new AppProperties.Tokens(Duration.ofHours(24), Duration.ofHours(1)));
    }
}
