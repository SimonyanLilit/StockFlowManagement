package com.stockflow.service;

import com.stockflow.domain.enums.PasswordCodePurpose;
import com.stockflow.entity.User;
import com.stockflow.service.port.PasswordCodeSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.mail.SimpleMailMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Coordinates email business operations and transactional rules.
 */
@Service
public class EmailService implements PasswordCodeSender {
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final JavaMailSender mailSender;
    private final String from;
    private final MessageSource messages;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${stockflow.mail.from}") String from,
            MessageSource messages) {
        this.mailSender = mailSender;
        this.from = from;
        this.messages = messages;
    }

    /**
     * Sends a localized password verification email.
     *
     * @param user         user used by the operation
     * @param purpose      purpose used by the operation
     * @param code         code used by the operation
     * @param validMinutes valid minutes used by the operation
     */
    @Override
    public void sendPasswordCode(
            User user, PasswordCodePurpose purpose, String code, long validMinutes) {
        var locale = LocaleContextHolder.getLocale();
        String action =
                messages.getMessage(
                        purpose == PasswordCodePurpose.PASSWORD_RESET
                                ? "mail.password.action.reset"
                                : "mail.password.action.change",
                        null,
                        locale);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject(messages.getMessage("mail.password.subject", null, locale));
        message.setText(
                messages.getMessage(
                        "mail.password.body",
                        new Object[]{user.getFirstName(), action, code, validMinutes},
                        locale));
        mailSender.send(message);
        log.info("Password verification email sent userId={} purpose={}", user.getId(), purpose);
    }
}
