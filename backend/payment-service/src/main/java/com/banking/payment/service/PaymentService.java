package com.banking.payment.service;

import com.banking.payment.dto.PaymentDtos.*;
import com.banking.payment.entity.Payment;
import com.banking.payment.exception.PaymentException;
import com.banking.payment.kafka.PaymentEventProducer;
import com.banking.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentEventProducer eventProducer;

    // ── UPI ───────────────────────────────────────────────────────────────────

    @Transactional
    public PaymentDto initiateUpiPayment(UUID userId, UpiPaymentRequest request) {
        Payment payment = Payment.builder()
                .paymentReference(generateRef("UPI"))
                .userId(userId)
                .fromAccountNumber(request.getFromAccountNumber())
                .paymentType(Payment.PaymentType.UPI)
                .status(Payment.PaymentStatus.INITIATED)
                .amount(request.getAmount())
                .currency("INR")
                .upiId(request.getUpiId())
                .description(request.getDescription())
                .fees(BigDecimal.ZERO)  // UPI is free up to ₹1 lakh
                .build();

        payment = paymentRepository.save(payment);

        try {
            // In production: call UPI switch (NPCI) via payment gateway
            // Simulating success for now
            payment.setStatus(Payment.PaymentStatus.SUCCESS);
            payment.setGatewayReference("NPCI" + System.currentTimeMillis());
            payment.setCompletedAt(LocalDateTime.now());
            payment = paymentRepository.save(payment);

            eventProducer.publishPaymentSuccess(payment);
            log.info("UPI payment success: {} -> {}", request.getFromAccountNumber(), request.getUpiId());
        } catch (Exception e) {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            payment.setFailureReason(e.getMessage());
            paymentRepository.save(payment);
            eventProducer.publishPaymentFailed(payment);
            throw new PaymentException("UPI payment failed: " + e.getMessage());
        }

        return toDto(payment);
    }

    // ── Card ──────────────────────────────────────────────────────────────────

    @Transactional
    public PaymentDto initiateCardPayment(UUID userId, CardPaymentRequest request) {
        // Mask card number: keep only last 4 digits
        String masked = "XXXX-XXXX-XXXX-" + request.getCardNumber().substring(12);

        Payment payment = Payment.builder()
                .paymentReference(generateRef("CRD"))
                .userId(userId)
                .fromAccountNumber(request.getFromAccountNumber())
                .paymentType(Payment.PaymentType.CARD)
                .status(Payment.PaymentStatus.INITIATED)
                .amount(request.getAmount())
                .currency("INR")
                .maskedCardNumber(masked)
                .cardType(request.getCardType())
                .description(request.getMerchantName())
                .fees(calculateCardFees(request.getAmount(), request.getCardType()))
                .build();

        payment = paymentRepository.save(payment);

        try {
            // In production: call Razorpay/Stripe/PayU API
            payment.setStatus(Payment.PaymentStatus.SUCCESS);
            payment.setGatewayReference("PG" + System.currentTimeMillis());
            payment.setCompletedAt(LocalDateTime.now());
            payment = paymentRepository.save(payment);

            eventProducer.publishPaymentSuccess(payment);
            log.info("Card payment success: {} amount: {}", masked, request.getAmount());
        } catch (Exception e) {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            payment.setFailureReason(e.getMessage());
            paymentRepository.save(payment);
            throw new PaymentException("Card payment failed: " + e.getMessage());
        }

        return toDto(payment);
    }

    // ── Bill Payment ──────────────────────────────────────────────────────────

    @Transactional
    public PaymentDto payBill(UUID userId, BillPaymentRequest request) {
        Payment payment = Payment.builder()
                .paymentReference(generateRef("BILL"))
                .userId(userId)
                .fromAccountNumber(request.getFromAccountNumber())
                .paymentType(Payment.PaymentType.BILL_PAYMENT)
                .status(Payment.PaymentStatus.INITIATED)
                .amount(request.getAmount())
                .currency("INR")
                .description("Bill: " + request.getBillerId() + " | Consumer: " + request.getConsumerNumber())
                .fees(new BigDecimal("2.00"))
                .build();

        payment = paymentRepository.save(payment);

        try {
            // In production: call BBPS (Bharat Bill Payment System) API
            payment.setStatus(Payment.PaymentStatus.SUCCESS);
            payment.setCompletedAt(LocalDateTime.now());
            payment = paymentRepository.save(payment);

            eventProducer.publishPaymentSuccess(payment);
            log.info("Bill payment success: biller={} consumer={}", request.getBillerId(), request.getConsumerNumber());
        } catch (Exception e) {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            payment.setFailureReason(e.getMessage());
            paymentRepository.save(payment);
            throw new PaymentException("Bill payment failed: " + e.getMessage());
        }

        return toDto(payment);
    }

    // ── History ───────────────────────────────────────────────────────────────

    public List<PaymentDto> getPaymentHistory(UUID userId, int page, int size) {
        Page<Payment> payments = paymentRepository
                .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size));
        return payments.getContent().stream().map(this::toDto).toList();
    }

    public PaymentDto getByReference(String reference) {
        return paymentRepository.findByPaymentReference(reference)
                .map(this::toDto)
                .orElseThrow(() -> new PaymentException("Payment not found: " + reference));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String generateRef(String prefix) {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String unique = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return prefix + date + unique;
    }

    private BigDecimal calculateCardFees(BigDecimal amount, String cardType) {
        // Credit card: 1.8% MDR, Debit card: 0.4% MDR
        double rate = "CREDIT".equalsIgnoreCase(cardType) ? 0.018 : 0.004;
        return amount.multiply(BigDecimal.valueOf(rate)).setScale(2, java.math.RoundingMode.CEILING);
    }

    private PaymentDto toDto(Payment p) {
        return PaymentDto.builder()
                .id(p.getId()).paymentReference(p.getPaymentReference())
                .paymentType(p.getPaymentType()).status(p.getStatus())
                .fromAccountNumber(p.getFromAccountNumber())
                .amount(p.getAmount()).fees(p.getFees())
                .currency(p.getCurrency()).upiId(p.getUpiId())
                .maskedCardNumber(p.getMaskedCardNumber())
                .beneficiaryName(p.getBeneficiaryName())
                .description(p.getDescription())
                .failureReason(p.getFailureReason())
                .createdAt(p.getCreatedAt()).completedAt(p.getCompletedAt())
                .build();
    }
}
