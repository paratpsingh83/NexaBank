package com.banking.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final SesClient sesClient;

    @Value("${aws.ses.from-email}")
    private String fromEmail;

    @Value("${aws.ses.from-name:BankingApp}")
    private String fromName;

    public void sendWelcomeEmail(String toEmail, String name) {
        String subject = "Welcome to BankingApp, " + name + "!";
        String body = """
                Dear %s,
                
                Welcome to BankingApp! Your account has been created successfully.
                
                You can now:
                • Check your account balance
                • Transfer funds
                • Pay bills and more
                
                Please complete your KYC verification to unlock all features.
                
                Best regards,
                BankingApp Team
                """.formatted(name);

        sendEmail(toEmail, subject, body);
        log.info("Welcome email sent to: {}", toEmail);
    }

    public void sendTransactionAlert(String userId, String reference,
                                     String type, BigDecimal amount) {
        // In real system, fetch email from user-service; using userId as placeholder
        String subject = "Transaction Alert: " + reference;
        String body = """
                Your account transaction alert:
                
                Reference Number : %s
                Transaction Type : %s
                Amount           : ₹%s
                Status           : Completed
                
                If you did not initiate this transaction, please contact support immediately.
                
                BankingApp Security Team
                """.formatted(reference, type, amount.toPlainString());

        // In production: look up user email from Redis cache or user-service
        log.info("Transaction alert prepared for userId: {} ref: {}", userId, reference);
        // sendEmail(userEmail, subject, body);
    }

    public void sendFraudAlert(String userId, String reference, String reason) {
        String subject = "⚠️ Suspicious Activity Detected on Your Account";
        String body = """
                IMPORTANT SECURITY ALERT
                
                We have detected suspicious activity on your account.
                
                Transaction Reference : %s
                Reason               : %s
                
                Your transaction has been flagged for review.
                If this was you, no action is needed.
                If this was NOT you, please call our helpline immediately: 1800-XXX-XXXX
                
                BankingApp Fraud Prevention Team
                """.formatted(reference, reason);

        log.warn("Fraud alert email prepared for userId: {}", userId);
        // sendEmail(userEmail, subject, body);
    }

    public void sendLoginAlert(String email, String ipAddress, String device) {
        String subject = "New Login to Your BankingApp Account";
        String body = """
                A new login was detected on your account.
                
                IP Address : %s
                Device     : %s
                
                If this was not you, please change your password immediately.
                
                BankingApp Team
                """.formatted(ipAddress, device);

        sendEmail(email, subject, body);
    }

    private void sendEmail(String to, String subject, String body) {
        try {
            SendEmailRequest request = SendEmailRequest.builder()
                    .source(fromName + " <" + fromEmail + ">")
                    .destination(Destination.builder().toAddresses(to).build())
                    .message(Message.builder()
                            .subject(Content.builder().data(subject).charset("UTF-8").build())
                            .body(Body.builder()
                                    .text(Content.builder().data(body).charset("UTF-8").build())
                                    .build())
                            .build())
                    .build();

            sesClient.sendEmail(request);
            log.info("Email sent to: {}", to);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }
}
