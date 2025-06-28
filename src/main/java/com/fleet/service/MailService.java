package com.fleet.service;

import com.fleet.config.FleetProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Outbound mail. Disabled by default: with {@code fleet.mail.enabled=false} messages are
 * logged instead of sent, so a dev box needs no SMTP server.
 */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender mailSender;
    private final FleetProperties properties;

    public MailService(JavaMailSender mailSender, FleetProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    public void send(String to, String subject, String body) {
        if (!properties.mail().enabled()) {
            log.info("Mail disabled - would have sent to {}: {}\n{}", to, subject, body);
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.mail().from());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        try {
            mailSender.send(message);
        } catch (Exception e) {
            // A dead SMTP server must not take a user-facing request down with it.
            log.warn("Could not send mail to {}: {}", to, e.getMessage());
        }
    }
}
