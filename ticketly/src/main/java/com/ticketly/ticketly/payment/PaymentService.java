package com.ticketly.ticketly.payment;

import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import com.ticketly.ticketly.exception.PaymentException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class PaymentService {

    @Value("${stripe.secret-key}")
    private String secretKey;

    public PaymentIntent createPaymentIntent(Long amount, String currency, String customerEmail) throws StripeException {
        PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
            .setAmount(amount)
            .setCurrency(currency)
            .setReceiptEmail(customerEmail)
            .setAutomaticPaymentMethods(
                PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                    .setEnabled(true)
                    .build()
            )
            .build();

        return PaymentIntent.create(params);
    }

    public PaymentIntent retrievePaymentIntent(String paymentIntentId) throws StripeException {
        return PaymentIntent.retrieve(paymentIntentId);
    }

    public void verifyPayment(String paymentIntentId, long expectedAmountCents, String userEmail) {
        try {
            PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);

            if (!"succeeded".equals(intent.getStatus())) {
                throw new PaymentException(
                    "Payment has status '" + intent.getStatus() + "', expected 'succeeded'"
                );
            }

            if (!Objects.equals(userEmail, intent.getReceiptEmail())) {
                throw new PaymentException("Payment intent does not belong to this user");
            }

            if (!Objects.equals(intent.getAmount(), expectedAmountCents)) {
                throw new PaymentException(
                    "Payment amount mismatch: expected " + expectedAmountCents + " cents, got " + intent.getAmount()
                );
            }
        } catch (StripeException e) {
            throw new RuntimeException("Failed to verify payment: " + e.getMessage(), e);
        }
    }
}
