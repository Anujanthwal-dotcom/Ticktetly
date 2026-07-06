package com.ticketly.ticketly.payment.internal;

import com.stripe.exception.StripeException;
import com.stripe.model.Charge;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.net.Webhook;
import com.ticketly.ticketly.payment.PaymentService;
import com.ticketly.ticketly.payment.dto.CreatePaymentIntentRequest;
import com.ticketly.ticketly.show.ShowResponse;
import com.ticketly.ticketly.show.ShowService;
import com.ticketly.ticketly.ticket.TicketService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final PaymentService paymentService;
    private final TicketService ticketService;
    private final ShowService showService;

    @Value("${stripe.webhook-secret}")
    private String webhookSecret;

    public PaymentController(PaymentService paymentService, TicketService ticketService, ShowService showService) {
        this.paymentService = paymentService;
        this.ticketService = ticketService;
        this.showService = showService;
    }

    @PostMapping("/create-intent")
    public ResponseEntity<?> createPaymentIntent(@AuthenticationPrincipal OAuth2User principal,
                                                  @Valid @RequestBody CreatePaymentIntentRequest body) {
        try {
            ShowResponse show = showService.getShowById(body.showId());
            long amountCents = show.price().multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValue();

            String email = principal != null ? principal.getAttribute("email") : "";

            PaymentIntent intent = paymentService.createPaymentIntent(amountCents, "usd", email);
            return ResponseEntity.ok(Map.of(
                "clientSecret", intent.getClientSecret(),
                "paymentIntentId", intent.getId()
            ));
        } catch (StripeException e) {
            log.error("Failed to create payment intent: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(Map.of("error", "Payment processing failed"));
        }
    }

    @PostMapping("/webhook")
    public ResponseEntity<String> handleWebhook(@RequestBody String payload,
                                                 @RequestHeader("Stripe-Signature") String sigHeader) {
        try {
            Event event = Webhook.constructEvent(payload, sigHeader, webhookSecret);

            switch (event.getType()) {
                case "payment_intent.succeeded" -> {
                    PaymentIntent intent = (PaymentIntent) event.getDataObjectDeserializer()
                        .getObject()
                        .orElseThrow(() -> new RuntimeException("Failed to parse PaymentIntent from event"));
                    log.info("Payment succeeded for intent: {}", intent.getId());
                    ticketService.handleSucceededPayment(intent.getId());
                }
                case "payment_intent.payment_failed" -> {
                    PaymentIntent intent = (PaymentIntent) event.getDataObjectDeserializer()
                        .getObject()
                        .orElseThrow(() -> new RuntimeException("Failed to parse PaymentIntent from event"));
                    log.warn("Payment failed for intent: {}", intent.getId());
                    ticketService.handleFailedPayment(intent.getId());
                }
                case "charge.refunded" -> {
                    Charge charge = (Charge) event.getDataObjectDeserializer()
                        .getObject()
                        .orElseThrow(() -> new RuntimeException("Failed to parse Charge from event"));
                    log.info("Charge refunded for intent: {}", charge.getPaymentIntent());
                    ticketService.handleRefund(charge.getPaymentIntent());
                }
                default -> log.info("Unhandled event type: {}", event.getType());
            }

            return ResponseEntity.ok("OK");
        } catch (com.stripe.exception.SignatureVerificationException e) {
            log.error("Invalid webhook signature: {}", e.getMessage());
            return ResponseEntity.status(400).body("Invalid signature");
        } catch (Exception e) {
            log.error("Error processing webhook: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body("Error processing webhook");
        }
    }
}
