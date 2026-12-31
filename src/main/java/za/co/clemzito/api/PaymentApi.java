
package za.co.clemzito.api;

import io.javalin.Javalin;
import za.co.clemzito.payments.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import io.javalin.http.staticfiles.Location;

public class PaymentApi {

    private final Javalin app;
    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;

    public PaymentApi(
            PaymentService paymentService,
            PaymentRepository paymentRepository
    ) {
        this.paymentService = Objects.requireNonNull(
                paymentService,
                "Payment service cannot be null"
        );

        this.paymentRepository = Objects.requireNonNull(
                paymentRepository,
                "Payment repository cannot be null"
        );
/**
 * Configures Javalin to serve frontend resources from the classpath.
 */
        app = Javalin.create(config -> {
            config.staticFiles.add("/public", Location.CLASSPATH);
        });

        // Check whether the API is running.
        app.get("/health", ctx ->
                ctx.status(200).json(Map.of("status", "UP"))
        );




        // Retrieve all payments, optionally filtered by status.
        app.get("/payments", ctx -> {
            String statusParameter = ctx.queryParam("status");

            List<Payment> payments;

            if (statusParameter == null || statusParameter.isBlank()) {
                payments = paymentRepository.findAll();

            } else {
                try {
                    PaymentStatus status = PaymentStatus.valueOf(
                            statusParameter.trim().toUpperCase(Locale.ROOT)
                    );

                    payments = paymentRepository.findByStatus(status);

                } catch (IllegalArgumentException exception) {
                    ctx.status(400).json(Map.of(
                            "error", "Invalid payment status"
                    ));
                    return;
                }
            }

            // Convert each payment into a JSON response.
            List<Map<String, Object>> response = payments.stream()
                    .map(payment -> Map.<String, Object>of(
                            "paymentId", payment.getPaymentId(),
                            "amount", payment.getAmount(),
                            "paymentMethod", payment.getPaymentMethod(),
                            "status", payment.getStatus()
                    ))
                    .toList();

            ctx.status(200).json(response);
        });

        // Retrieve an existing payment by its ID.
        app.get("/payments/{paymentId}", ctx -> {
            String paymentId = ctx.pathParam("paymentId");

            var paymentResult = paymentRepository.findById(paymentId);

            // Return 404 if the payment does not exist.
            if (paymentResult.isEmpty()) {
                ctx.status(404).json(Map.of(
                        "error", "Payment not found"
                ));
                return;
            }

            Payment payment = paymentResult.get();

            // Return the payment details.
            ctx.status(200).json(Map.of(
                    "paymentId", payment.getPaymentId(),
                    "amount", payment.getAmount(),
                    "paymentMethod", payment.getPaymentMethod(),
                    "status", payment.getStatus()
            ));
        });

        // Update an existing payment.
        app.put("/payments/{paymentId}", ctx -> {
            String paymentId = ctx.pathParam("paymentId");

            var paymentResult = paymentRepository.findById(paymentId);

            // Return 404 if the payment does not exist.
            if (paymentResult.isEmpty()) {
                ctx.status(404).json(Map.of(
                        "error", "Payment not found"
                ));
                return;
            }

            try {
                PaymentRequest request;

                // Handle malformed JSON in the request body.
                try {
                    request = ctx.bodyAsClass(PaymentRequest.class);
                } catch (Exception exception) {
                    ctx.status(400).json(Map.of(
                            "error", "Invalid payment details"
                    ));
                    return;
                }

                // Validate the required update fields.
                if (request.amount == null || request.amount.isBlank()
                        || request.paymentMethod == null
                        || request.paymentMethod.isBlank()) {

                    ctx.status(400).json(Map.of(
                            "error", "Invalid payment details"
                    ));
                    return;
                }

                Payment existingPayment = paymentResult.get();

                // Create the updated payment details.
                Payment updatedPayment = new Payment(
                        paymentId,
                        new BigDecimal(request.amount),
                        PaymentMethod.valueOf(request.paymentMethod)
                );

                // Preserve the existing status.
                if (existingPayment.getStatus() != PaymentStatus.PENDING) {
                    updatedPayment.setStatus(existingPayment.getStatus());
                }

                // Save the updated payment.
                paymentService.updatePayment(updatedPayment);

                ctx.status(200).json(Map.of(
                        "paymentId", updatedPayment.getPaymentId(),
                        "amount", updatedPayment.getAmount(),
                        "paymentMethod", updatedPayment.getPaymentMethod(),
                        "status", updatedPayment.getStatus()
                ));

            } catch (IllegalArgumentException exception) {
                ctx.status(400).json(Map.of(
                        "error", "Invalid payment details"
                ));
            }
        });

        // Create and process a new payment.
        app.post("/payments", ctx -> {
            try {
                PaymentRequest request;

                // Handle malformed JSON in the request body.
                try {
                    request = ctx.bodyAsClass(PaymentRequest.class);
                } catch (Exception exception) {
                    ctx.status(400).json(Map.of(
                            "error", "Invalid payment details"
                    ));
                    return;
                }

                // Validate the required payment fields.
                if (request.paymentId == null || request.paymentId.isBlank()
                        || request.amount == null || request.amount.isBlank()
                        || request.paymentMethod == null
                        || request.paymentMethod.isBlank()) {

                    ctx.status(400).json(Map.of(
                            "error", "Invalid payment details"
                    ));
                    return;
                }

                // Create the payment.
                Payment payment = new Payment(
                        request.paymentId,
                        new BigDecimal(request.amount),
                        PaymentMethod.valueOf(request.paymentMethod)
                );

                // Process and save the payment through the service.
                paymentService.processPayment(payment);

                // Return 201 because a new payment was created.
                ctx.status(201).json(Map.of(
                        "paymentId", payment.getPaymentId(),
                        "amount", payment.getAmount(),
                        "paymentMethod", payment.getPaymentMethod(),
                        "status", payment.getStatus()
                ));

            } catch (IllegalArgumentException exception) {
                ctx.status(400).json(Map.of(
                        "error", "Invalid payment details"
                ));
            }
        });


        // Refund an existing successful payment.
        app.post("/payments/{paymentId}/refund", ctx -> {

            // Get the payment ID from the URL.
            String paymentId = ctx.pathParam("paymentId");

            // Search for the payment in the repository.
            var paymentResult = paymentRepository.findById(paymentId);

            // Return 404 if the payment does not exist.
            if (paymentResult.isEmpty()) {
                ctx.status(404).json(Map.of(
                        "error", "Payment not found"
                ));
                return;
            }

            // Get the existing payment.
            Payment payment = paymentResult.get();

            try {
                // Ask the service to refund the payment.
                paymentService.refundPayment(payment);

                // Return the updated payment.
                ctx.status(200).json(Map.of(
                        "paymentId", payment.getPaymentId(),
                        "amount", payment.getAmount(),
                        "paymentMethod", payment.getPaymentMethod(),
                        "status", payment.getStatus()
                ));

            } catch (IllegalStateException exception) {
                // Return 409 if the payment cannot be refunded.
                ctx.status(409).json(Map.of(
                        "error", exception.getMessage()
                ));
            }
        });


        // Cancel an existing pending payment.
        app.post("/payments/{paymentId}/cancel", ctx -> {

            // Get the payment ID from the URL.
            String paymentId = ctx.pathParam("paymentId");

            // Search for the payment in the repository.
            var paymentResult = paymentRepository.findById(paymentId);

            // Return 404 if the payment does not exist.
            if (paymentResult.isEmpty()) {
                ctx.status(404).json(Map.of(
                        "error", "Payment not found"
                ));
                return;
            }

            // Get the existing payment.
            Payment payment = paymentResult.get();

            try {
                // Ask the service to cancel the payment.
                paymentService.cancelPayment(payment);

                // Return the updated payment.
                ctx.status(200).json(Map.of(
                        "paymentId", payment.getPaymentId(),
                        "amount", payment.getAmount(),
                        "paymentMethod", payment.getPaymentMethod(),
                        "status", payment.getStatus()
                ));

            } catch (IllegalStateException exception) {
                // Return 409 if the payment cannot be cancelled.
                ctx.status(409).json(Map.of(
                        "error", exception.getMessage()
                ));
            }
        });
    }

    // Provide access to the Javalin application for starting and testing it.
    public Javalin getApp() {
        return app;
    }

    // Represents the JSON request body for creating or updating payments.
    public static class PaymentRequest {

        public String paymentId;
        public String amount;
        public String paymentMethod;
    }
}
