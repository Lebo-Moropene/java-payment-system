
package za.co.clemzito.api;

import io.javalin.Javalin;
import za.co.clemzito.payments.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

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

        app = Javalin.create();

        // Check whether the API is running.
        app.get("/health", ctx ->
                ctx.status(200).json(Map.of("status", "UP"))
        );

        // Retrieve all payments.
        app.get("/payments", ctx ->{
            String statusParameter = ctx.queryParam("status");

            List<Payment> payments;

            if(statusParameter == null || statusParameter.isBlank()){
                payments = paymentRepository.findAll();

            }else {

                try {
                    PaymentStatus status = PaymentStatus.valueOf(
                            statusParameter.trim().toUpperCase(Locale.ROOT)
                    );

                    payments = paymentRepository.findByStatus(status);
                } catch (IllegalArgumentException exception){

                    ctx.status(400).json(Map.of(
                            "error", "Invalid payment status"
                    ));
                    return;
                }
            }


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

            if (paymentResult.isEmpty()) {
                ctx.status(404).json(Map.of(
                        "error", "Payment not found"
                ));
                return;
            }

            Payment payment = paymentResult.get();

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

            if (paymentResult.isEmpty()) {
                ctx.status(404).json(Map.of(
                        "error", "Payment not found"
                ));
                return;
            }

            try {
                PaymentRequest request;

                try {
                    request = ctx.bodyAsClass(PaymentRequest.class);
                } catch (Exception exception) {
                    ctx.status(400).json(Map.of(
                            "error", "Invalid payment details"
                    ));
                    return;
                }

                if (request.amount == null || request.amount.isBlank()
                        || request.paymentMethod == null
                        || request.paymentMethod.isBlank()) {

                    ctx.status(400).json(Map.of(
                            "error", "Invalid payment details"
                    ));
                    return;
                }

                Payment existingPayment = paymentResult.get();

                Payment updatedPayment = new Payment(
                        paymentId,
                        new BigDecimal(request.amount),
                        PaymentMethod.valueOf(request.paymentMethod)
                );

                if (existingPayment.getStatus() != PaymentStatus.PENDING) {
                    updatedPayment.setStatus(existingPayment.getStatus());
                }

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

                try {
                    request = ctx.bodyAsClass(PaymentRequest.class);
                } catch (Exception exception) {
                    ctx.status(400).json(Map.of(
                            "error", "Invalid payment details"
                    ));
                    return;
                }
                if (request.paymentId == null || request.paymentId.isBlank()
                    || request.amount == null || request.amount.isBlank()
                    || request.paymentMethod == null || request.paymentMethod.isBlank()) {

                    ctx.status(400).json(Map.of(
                            "error", "Invalid payment details"
                    ));
                    return;
                }

                Payment payment = new Payment(
                        request.paymentId,
                        new BigDecimal(request.amount),
                        PaymentMethod.valueOf(request.paymentMethod)
                );

                paymentService.processPayment(payment);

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
    }

    public Javalin getApp() {
        return app;
    }

    public static class PaymentRequest {

        public String paymentId;
        public String amount;
        public String paymentMethod;
    }

}
