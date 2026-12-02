package com.railconnectai.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;
    private final String operatingMode;
    private final String fromAddress;
    private final String mailHost;

    public EmailNotificationService(JavaMailSender mailSender,
                                    @Value("${railconnect.mode:DEMO}") String operatingMode,
                                    @Value("${spring.mail.username:noreply@railconnect.ai}") String fromAddress,
                                    @Value("${spring.mail.host:localhost}") String mailHost) {
        this.mailSender = mailSender;
        this.operatingMode = operatingMode;
        this.fromAddress = (fromAddress != null && !fromAddress.isBlank()) ? fromAddress : "noreply@railconnect.ai";
        this.mailHost = mailHost;
    }

    public void sendOtpEmail(String toEmail, String otpCode, String purposeLabel) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toEmail);
            message.setSubject("RAILCONNECT AI - Your " + purposeLabel + " OTP");
            message.setText("Your one-time verification code is: " + otpCode
                    + "\nThis code expires in 5 minutes. Do not share it with anyone.");
            mailSender.send(message);
            log.info("Real OTP email dispatched via {} to {}", mailHost, toEmail);
        } catch (MailException ex) {
            if ("DEMO".equalsIgnoreCase(operatingMode) && "localhost".equalsIgnoreCase(mailHost)) {
                log.info("[DEMO MODE] Local SMTP not running; OTP for {} ({}) generated.", toEmail, purposeLabel);
            } else {
                log.error("Failed to send OTP email via {} to {}: {}", mailHost, toEmail, ex.getMessage());
                throw new IllegalStateException("Unable to send OTP email via " + mailHost + ": " + ex.getMessage());
            }
        }
    }
}
