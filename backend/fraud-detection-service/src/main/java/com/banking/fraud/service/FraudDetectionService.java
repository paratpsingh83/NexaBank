package com.banking.fraud.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class FraudDetectionService {

    private final RedisTemplate<String, String> redisTemplate;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    // Thresholds
    private static final BigDecimal HIGH_AMOUNT       = new BigDecimal("200000");  // 2 lakh
    private static final BigDecimal VELOCITY_LIMIT    = new BigDecimal("500000");  // 5 lakh / hour
    private static final int        MAX_TXN_PER_HOUR  = 15;
    private static final int        MAX_TXN_PER_DAY   = 50;

    public FraudResult analyze(Map<String, Object> txnEvent) {
        String accountNumber = (String) txnEvent.get("fromAccount");
        String userId        = (String) txnEvent.get("userId");
        String reference     = (String) txnEvent.get("referenceNumber");
        BigDecimal amount    = new BigDecimal(txnEvent.get("amount").toString());

        List<String> flags   = new ArrayList<>();
        int riskScore        = 0;

        // ── Rule 1: High value transaction ──────────────────────────────
        if (amount.compareTo(HIGH_AMOUNT) > 0) {
            flags.add("HIGH_VALUE_TRANSACTION: " + amount);
            riskScore += 30;
            log.warn("Rule 1 triggered: high value {} for account {}", amount, accountNumber);
        }

        // ── Rule 2: Velocity check - txn count in last hour ─────────────
        String hourKey   = "fraud:hourly:" + accountNumber;
        Long hourCount   = redisTemplate.opsForValue().increment(hourKey);
        if (hourCount == 1) redisTemplate.expire(hourKey, 1, TimeUnit.HOURS);

        if (hourCount != null && hourCount > MAX_TXN_PER_HOUR) {
            flags.add("VELOCITY_EXCEEDED: " + hourCount + " txns/hour");
            riskScore += 40;
        }

        // ── Rule 3: Amount velocity - total amount in last hour ──────────
        String amtKey = "fraud:amount_hourly:" + accountNumber;
        String prevAmtStr = redisTemplate.opsForValue().get(amtKey);
        BigDecimal prevAmt = prevAmtStr != null ? new BigDecimal(prevAmtStr) : BigDecimal.ZERO;
        BigDecimal newTotal = prevAmt.add(amount);
        redisTemplate.opsForValue().set(amtKey, newTotal.toPlainString(), 1, TimeUnit.HOURS);

        if (newTotal.compareTo(VELOCITY_LIMIT) > 0) {
            flags.add("AMOUNT_VELOCITY_EXCEEDED: total " + newTotal + "/hour");
            riskScore += 50;
        }

        // ── Rule 4: New account (< 24 hrs old) high transfer ─────────────
        String newAcctKey = "new_account:" + accountNumber;
        boolean isNewAccount = Boolean.TRUE.toString().equals(
                redisTemplate.opsForValue().get(newAcctKey));
        if (isNewAccount && amount.compareTo(new BigDecimal("50000")) > 0) {
            flags.add("NEW_ACCOUNT_HIGH_TRANSFER");
            riskScore += 35;
        }

        // ── Rule 5: Odd hours (11PM - 5AM) ───────────────────────────────
        int hour = LocalDateTime.now().getHour();
        if ((hour >= 23 || hour <= 4) && amount.compareTo(new BigDecimal("100000")) > 0) {
            flags.add("ODD_HOURS_HIGH_VALUE");
            riskScore += 20;
        }

        // ── Determine result ─────────────────────────────────────────────
        FraudDecision decision;
        if      (riskScore >= 80) decision = FraudDecision.BLOCK;
        else if (riskScore >= 50) decision = FraudDecision.REVIEW;
        else if (riskScore >= 30) decision = FraudDecision.ALERT;
        else                      decision = FraudDecision.ALLOW;

        FraudResult result = new FraudResult(reference, accountNumber, riskScore, decision, flags);

        if (decision == FraudDecision.BLOCK || decision == FraudDecision.REVIEW) {
            publishFraudAlert(txnEvent, result);
        }

        log.info("Fraud analysis: ref={} score={} decision={} flags={}",
                reference, riskScore, decision, flags);
        return result;
    }

    private void publishFraudAlert(Map<String, Object> txnEvent, FraudResult result) {
        Map<String, Object> alert = new HashMap<>();
        alert.put("eventType", "FRAUD_ALERT");
        alert.put("referenceNumber", result.referenceNumber());
        alert.put("accountNumber", result.accountNumber());
        alert.put("riskScore", result.riskScore());
        alert.put("decision", result.decision().name());
        alert.put("flags", result.flags());
        alert.put("userId", txnEvent.get("userId"));
        alert.put("amount", txnEvent.get("amount"));
        alert.put("timestamp", LocalDateTime.now().toString());

        kafkaTemplate.send("fraud-alerts", result.accountNumber(), alert);
        kafkaTemplate.send("notifications", result.accountNumber(), alert);
    }

    public record FraudResult(
            String referenceNumber,
            String accountNumber,
            int riskScore,
            FraudDecision decision,
            List<String> flags) {}

    public enum FraudDecision { ALLOW, ALERT, REVIEW, BLOCK }
}
