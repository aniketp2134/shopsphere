package com.shopsphere.service;

import com.shopsphere.entity.Order;
import com.shopsphere.entity.Payment;
import com.shopsphere.exception.BadRequestException;
import com.shopsphere.exception.ResourceNotFoundException;
import com.shopsphere.repository.OrderRepository;
import com.shopsphere.repository.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final NotificationService notificationService;

    @Value("${app.razorpay.key-id:rzp_test_placeholder_key}")
    private String keyId;

    @Value("${app.razorpay.key-secret:rzp_test_placeholder_secret}")
    private String keySecret;

    @Value("${app.razorpay.webhook-secret:shopsphere_webhook_secret_2026}")
    private String webhookSecret;

    @Value("${app.razorpay.mock-mode:true}")
    private boolean mockMode;

    public PaymentService(PaymentRepository paymentRepository,
                          OrderRepository orderRepository,
                          NotificationService notificationService) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public Map<String, Object> createPaymentOrder(String email, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        if (!order.getUser().getEmail().equalsIgnoreCase(email)) {
            throw new BadRequestException("Unauthorized payment request");
        }

        String gatewayOrderId = "order_rzp_" + UUID.randomUUID().toString().substring(0, 10);

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setGateway("RAZORPAY");
        payment.setGatewayOrderId(gatewayOrderId);
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency("INR");
        payment.setStatus("CREATED");
        paymentRepository.save(payment);

        return Map.of(
                "gateway", "RAZORPAY",
                "mockMode", mockMode,
                "keyId", keyId,
                "gatewayOrderId", gatewayOrderId,
                "orderId", order.getId(),
                "orderNumber", order.getOrderNumber(),
                "amountInPaise", order.getTotalAmount().multiply(java.math.BigDecimal.valueOf(100)).longValue(),
                "currency", "INR"
        );
    }

    @Transactional
    public Map<String, Object> verifyPayment(String gatewayOrderId, String gatewayPaymentId, String signature) {
        Payment payment = paymentRepository.findByGatewayOrderId(gatewayOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment record not found"));

        if (!mockMode) {
            String expected = hmacSha256(gatewayOrderId + "|" + gatewayPaymentId, keySecret);
            if (!expected.equals(signature)) {
                payment.setStatus("FAILED");
                paymentRepository.save(payment);
                throw new BadRequestException("Payment signature verification failed");
            }
        }

        payment.setGatewayPaymentId(gatewayPaymentId);
        payment.setGatewaySignature(signature != null ? signature : "MOCK_VERIFIED");
        payment.setStatus("CAPTURED");
        paymentRepository.save(payment);

        Order order = payment.getOrder();
        order.setPaymentStatus("PAID");
        order.setStatus("CONFIRMED");
        orderRepository.save(order);

        notificationService.notifyUser(order.getUser(), "Payment Confirmed: " + order.getOrderNumber(),
                "Payment of Rs. " + order.getTotalAmount() + " received. Your order is confirmed!");

        return Map.of("status", "CAPTURED", "orderNumber", order.getOrderNumber(), "orderStatus", order.getStatus());
    }

    @Transactional
    public Map<String, String> handleWebhook(String rawPayload, String headerSignature, String gatewayOrderId, String gatewayPaymentId) {
        if (!mockMode) {
            String expected = hmacSha256(rawPayload, webhookSecret);
            if (headerSignature == null || !expected.equals(headerSignature)) {
                throw new BadRequestException("Invalid Razorpay webhook signature");
            }
        }
        verifyPayment(gatewayOrderId, gatewayPaymentId, headerSignature);
        return Map.of("webhook", "verified");
    }

    public String hmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to compute HMAC SHA256", e);
        }
    }
}
