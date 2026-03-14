package com.banking.notification.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.MessageAttributeValue;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import java.math.BigDecimal;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class SmsService {

    private final SnsClient snsClient;

    public void sendTransactionSms(String userId, String reference, BigDecimal amount) {
        String message = String.format(
                "BankingApp: Txn of Rs.%.2f completed. Ref: %s. Not you? Call 1800-XXX-XXXX",
                amount, reference);
        log.info("SMS prepared for userId: {} ref: {}", userId, reference);
        // In production: fetch phone from user-service, then sendSms(phone, message)
    }

    public void sendOtp(String phone, String otp) {
        String message = String.format(
                "BankingApp OTP: %s. Valid for 5 mins. DO NOT share this with anyone.", otp);
        sendSms(phone, message, "Transactional");
        log.info("OTP SMS sent to: {}", phone);
    }

    public void sendFraudAlertSms(String userId, String reference) {
        String message = String.format(
                "ALERT: Suspicious activity on your account. Ref: %s. Call 1800-XXX-XXXX immediately.", reference);
        log.warn("Fraud alert SMS prepared for userId: {}", userId);
        // sendSms(phone, message, "Transactional");
    }

    private void sendSms(String phoneNumber, String message, String smsType) {
        try {
            PublishRequest request = PublishRequest.builder()
                    .phoneNumber(phoneNumber)
                    .message(message)
                    .messageAttributes(Map.of(
                            "AWS.SNS.SMS.SMSType",
                            MessageAttributeValue.builder()
                                    .dataType("String")
                                    .stringValue(smsType)
                                    .build(),
                            "AWS.SNS.SMS.SenderID",
                            MessageAttributeValue.builder()
                                    .dataType("String")
                                    .stringValue("BANKAPP")
                                    .build()
                    ))
                    .build();

            snsClient.publish(request);
            log.info("SMS sent to: {}", phoneNumber);
        } catch (Exception e) {
            log.error("Failed to send SMS to {}: {}", phoneNumber, e.getMessage());
        }
    }
}
