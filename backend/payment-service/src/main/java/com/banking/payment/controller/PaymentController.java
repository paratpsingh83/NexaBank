package com.banking.payment.controller;

import com.banking.payment.dto.PaymentDtos.*;
import com.banking.payment.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/upi")
    public ResponseEntity<ApiResponse<PaymentDto>> upiPayment(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody UpiPaymentRequest request) {
        PaymentDto result = paymentService.initiateUpiPayment(UUID.fromString(userId), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("UPI payment initiated", result));
    }

    @PostMapping("/card")
    public ResponseEntity<ApiResponse<PaymentDto>> cardPayment(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody CardPaymentRequest request) {
        PaymentDto result = paymentService.initiateCardPayment(UUID.fromString(userId), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Card payment initiated", result));
    }

    @PostMapping("/bill")
    public ResponseEntity<ApiResponse<PaymentDto>> billPayment(
            @RequestHeader("X-User-Id") String userId,
            @Valid @RequestBody BillPaymentRequest request) {
        PaymentDto result = paymentService.payBill(UUID.fromString(userId), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Bill payment initiated", result));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<List<PaymentDto>>> history(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        List<PaymentDto> history = paymentService.getPaymentHistory(UUID.fromString(userId), page, size);
        return ResponseEntity.ok(ApiResponse.success("Payment history fetched", history));
    }

    @GetMapping("/{reference}")
    public ResponseEntity<ApiResponse<PaymentDto>> getByRef(@PathVariable String reference) {
        PaymentDto payment = paymentService.getByReference(reference);
        return ResponseEntity.ok(ApiResponse.success("Payment fetched", payment));
    }
}
