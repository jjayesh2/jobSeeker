package com.jobconnect.service;

import com.jobconnect.config.EnvConfig;
import com.jobconnect.exception.EmailSendException;
import com.jobconnect.model.OtpPurpose;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Sends transactional OTP emails using Gmail SMTP (TLS on port 587) and Jakarta Mail.
 * Credentials are read strictly from environment variables.
 */
public class EmailService {

    private static final Logger LOGGER = Logger.getLogger(EmailService.class.getName());
    private static final String GMAIL_SMTP_HOST = "smtp.gmail.com";
    private static final String GMAIL_SMTP_PORT = "587";

    /**
     * Sends a 6-digit OTP email for registration verification or password reset.
     * Never logs the OTP code or SMTP password.
     */
    public void sendOtpEmail(String recipientEmail, String recipientName, String plainOtp, OtpPurpose purpose) {
        final String senderEmail;
        final String appPassword;
        try {
            senderEmail = EnvConfig.getRequired(EnvConfig.MAIL_USERNAME);
            appPassword = EnvConfig.getRequired(EnvConfig.MAIL_APP_PASSWORD);
        } catch (IllegalStateException ex) {
            LOGGER.log(Level.SEVERE, "Gmail SMTP environment variables are not configured.");
            throw new EmailSendException(
                    "Email service is not configured. Please check Gmail SMTP environment variables.",
                    ex
            );
        }

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.starttls.required", "true");
        props.put("mail.smtp.host", GMAIL_SMTP_HOST);
        props.put("mail.smtp.port", GMAIL_SMTP_PORT);
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");

        Session mailSession = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(senderEmail, appPassword);
            }
        });

        try {
            MimeMessage message = new MimeMessage(mailSession);
            message.setFrom(new InternetAddress(senderEmail, "JobConnect"));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail, false));

            String subject = (purpose == OtpPurpose.REGISTRATION)
                    ? "JobConnect - Verify Your Email Address"
                    : "JobConnect - Password Reset Code";
            message.setSubject(subject, StandardCharsets.UTF_8.name());

            String safeName = (recipientName == null || recipientName.isBlank()) ? "there" : recipientName.trim();
            String actionLabel = (purpose == OtpPurpose.REGISTRATION)
                    ? "complete your JobConnect registration"
                    : "reset your JobConnect password";

            String body = "Hello " + safeName + ",\n\n"
                    + "Your 6-digit verification code to " + actionLabel + " is:\n\n"
                    + "    " + plainOtp + "\n\n"
                    + "This code expires in 5 minutes and allows up to 5 wrong attempts.\n"
                    + "If you did not request this code, you can safely ignore this email.\n\n"
                    + "- JobConnect Team";

            message.setText(body, StandardCharsets.UTF_8.name());
            Transport.send(message);

            LOGGER.log(Level.INFO, "Sent {0} OTP email to {1}", new Object[]{purpose, recipientEmail});
        } catch (MessagingException | java.io.UnsupportedEncodingException ex) {
            LOGGER.log(Level.SEVERE, "Failed to send OTP email via Gmail SMTP.", ex);
            throw new EmailSendException(
                    "Could not send verification email right now. Please verify Gmail SMTP settings and try again.",
                    ex
            );
        }
    }
}
