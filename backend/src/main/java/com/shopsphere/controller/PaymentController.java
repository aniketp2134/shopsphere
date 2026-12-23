package com.shopsphere.controller;

import com.shopsphere.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createPayment(Authentication auth, @RequestBody Map<String, Long> body) {
        Long orderId = body.get("orderId");
        return ResponseEntity.ok(paymentService.createPaymentOrder(auth.getName(), orderId));
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, Object>> verifyPayment(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(paymentService.verifyPayment(
                body.get("gatewayOrderId"),
                body.get("gatewayPaymentId"),
                body.get("signature")
        ));
    }

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, String>> webhook(
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestBody Map<String, String> payload) {
        return ResponseEntity.ok(paymentService.handleWebhook(
                payload.toString(),
                signature,
                payload.get("gatewayOrderId"),
                payload.get("gatewayPaymentId")
        ));
    }
}
