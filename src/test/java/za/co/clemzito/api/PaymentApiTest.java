
package za.co.clemzito.api;

import io.javalin.Javalin;
import org.junit.jupiter.api.Test;
import za.co.clemzito.payments.InMemoryPaymentRepository;
import za.co.clemzito.payments.PaymentRepository;
import za.co.clemzito.payments.PaymentService;
import za.co.clemzito.payments.Payment;
import za.co.clemzito.payments.PaymentMethod;
import za.co.clemzito.payments.PaymentStatus;


import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;



import java.math.BigDecimal;

public class PaymentApiTest {

    @Test
    void healthEndpointReturnsOk() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(repository, payment -> PaymentStatus.SUCCESSFUL);

        Javalin app = new PaymentApi(service, repository).getApp();

        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/health"
                    ))
                    .GET()
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(200, response.statusCode());
            assertEquals("{\"status\":\"UP\"}", response.body());

        } finally {
            app.stop();
        }
    }


    @Test
    void homeEndpointReturnsProjectInformation() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Javalin app = new PaymentApi(service, repository).getApp();

        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/"
                    ))
                    .GET()
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains("PayFlow"));
            assertTrue(response.body().contains("Explore what you can do"));

        } finally {
            app.stop();
        }
    }


    @Test
    void createsPaymentAndReturnsCreated() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(repository, payment -> PaymentStatus.SUCCESSFUL);

        Javalin app = new PaymentApi(service, repository).getApp();

        app.start(0);

        try {
            String json = """
                    {
                        "paymentId": "PAY-API-001",
                        "amount": "150.00",
                        "paymentMethod": "DEBIT_CARD"
                    }
                    """;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/payments"
                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(201, response.statusCode());
            assertTrue(
                    response.body().contains("\"status\":\"SUCCESSFUL\"")
            );

        } finally {
            app.stop();
        }
    }

    @Test
    void retrievesAllPayments() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(repository, payment -> PaymentStatus.SUCCESSFUL);

        Javalin app = new PaymentApi(service, repository).getApp();

        app.start(0);

        try {
            HttpClient client = HttpClient.newHttpClient();

            String firstPayment = """
                    {
                        "paymentId": "PAY-ALL-001",
                        "amount": "100.00",
                        "paymentMethod": "CREDIT_CARD"
                    }
                    """;

            String secondPayment = """
                    {
                        "paymentId": "PAY-ALL-002",
                        "amount": "250.00",
                        "paymentMethod": "DEBIT_CARD"
                    }
                    """;

            HttpRequest firstRequest = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/payments"
                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(firstPayment))
                    .build();

            HttpRequest secondRequest = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/payments"
                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(secondPayment))
                    .build();

            client.send(
                    firstRequest,
                    HttpResponse.BodyHandlers.ofString()
            );

            client.send(
                    secondRequest,
                    HttpResponse.BodyHandlers.ofString()
            );

            HttpRequest getRequest = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/payments"
                    ))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    getRequest,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(200, response.statusCode());

            assertTrue(response.body().contains("PAY-ALL-001"));
            assertTrue(response.body().contains("PAY-ALL-002"));

        } finally {
            app.stop();
        }
    }

    @Test
    void filtersPaymentsByStatus() throws Exception{
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(repository, payment -> PaymentStatus.SUCCESSFUL);

        Payment successfulPayment = new Payment(
                "PAY-FILTER-001",
                new BigDecimal("500.00"),
                PaymentMethod.CREDIT_CARD
        );
        successfulPayment.setStatus((PaymentStatus.SUCCESSFUL));

        Payment pendingPayment = new Payment(
                "PAY-FILTER-002",
                new BigDecimal("250.00"),
                PaymentMethod.DEBIT_CARD
        );

        pendingPayment.setStatus(PaymentStatus.PENDING);

        repository.save(successfulPayment);
        repository.save(pendingPayment);

        Javalin app = new PaymentApi(service, repository).getApp();

        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                + "/payments?status=SUCCESSFUL"
                    ))
                    .GET()
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains("PAY-FILTER-001"));
            assertTrue(!response.body().contains("PAY-FILTER-002"));

        } finally {
            app.stop();
        }
    }

    @Test
    void rejectsInvalidPaymentStatus() throws Exception{
        PaymentRepository repository =  new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(repository, payment -> PaymentStatus.SUCCESSFUL);

        Javalin app = new PaymentApi(service, repository).getApp();

        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments?status=UNKNOWN"
                    ))
                    .GET()
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(400, response.statusCode());
            assertTrue(response.body().contains("Invalid payment status"));
        }finally{
            app.stop();
        }
    }

    /**
     * Summary: Verifies that a payment request without a payment ID is rejected.
     */

    @Test
    void rejectsPaymentRequestWithMissingPaymentId() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(repository, payment -> PaymentStatus.SUCCESSFUL);

        Javalin app = new PaymentApi(service, repository).getApp();

        app.start(0);

        try {
            String json = """
                    {
                        "amount": "150.00",
                        "paymentMethod": "DEBIT_CARD"
                    }
                    """;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/payments"

                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(400, response.statusCode());
            assertTrue(
                    response.body()
                            .contains("Invalid payment details")
            );
        }finally {
            app.stop();
        }
    }

    /**
     * Verifies that an existing payment can be updated through the API.
     */
    @Test
    void updatesExistingPayment() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Payment originalPayment = new Payment(
                "PAY-UPDATE-001",
                new BigDecimal("150.00"),
                PaymentMethod.DEBIT_CARD
        );

        originalPayment.setStatus(PaymentStatus.SUCCESSFUL);
        repository.save(originalPayment);

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            String json = """
                    {
                        "amount": "200.00",
                        "paymentMethod": "CREDIT_CARD"
                    }
                    """;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-UPDATE-001"
                    ))
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            Payment updatedPayment = repository.findById(
                    "PAY-UPDATE-001"
            ).orElseThrow();

            assertEquals(200, response.statusCode());
            assertEquals(new BigDecimal("200.00"), updatedPayment.getAmount());
            assertEquals(PaymentMethod.CREDIT_CARD, updatedPayment.getPaymentMethod());
            assertEquals(PaymentStatus.SUCCESSFUL, updatedPayment.getStatus());

        } finally {
            app.stop();
        }
    }

    /**
     * Verifies that updating a nonexistent payment returns not found
     */

    @Test
    void rejectsUpdateWhenPaymentDoesNotExist() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try{
            String json = """
                    {
                        "amount": "200.00",
                        "paymentMethod": "CREDIT_CARD"
                    }
                    """;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                            + "/payments/PAY-MISSING"
                    ))
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(404, response.statusCode());
            assertTrue(response.body().contains("Payment not found"));
        } finally {
            app.stop();
        }

    }


    /**
     * Verifies that an update with an invalid amount is rejected
     */

    @Test
    void rejectsUpdateWithInvalidAmount() throws Exception{
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );
        repository.save(new Payment(
                "PAY-UPDATE-002",
                new BigDecimal("150.00"),
                PaymentMethod.DEBIT_CARD
        ));

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try{
            String json = """
                    {
                        "amount": "invalid",
                        "paymentMethod": "CREDIT_CARD"
                    }
                    """;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                            + "/payments/PAY-UPDATE-002"
                    ))
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(400, response.statusCode());
            assertTrue(response.body().contains("Invalid payment details"));
        }finally {
            app.stop();
        }
    }

    /**
     * Verifies that a payment with an invalid payment method
     */

    @Test
    void rejectsPaymentWithInvalidPaymentMethod() throws Exception{
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );
        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try{
            String json = """
                    {
                        "paymentId": "PAY-INVALID-001",
                        "amount": "150.00",
                        "paymentMethod": "BITCOIN"
                    }
                    """;
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/payments"
                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(400, response.statusCode());
            assertTrue(response.body().contains("Invalid payment details"));

        }finally {
            app.stop();
        }

    }

    /**
     * Verifies that a payment with a zero amount is rejected.
     */
    @Test
    void rejectsPaymentWithZeroAmount() throws  Exception{
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );
        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try{
            String json = """
                    {
                        "paymentId": "PAY-ZERO-001",
                        "amount": "0.00",
                        "paymentMethod": "DEBIT_CARD"
                    }
                    """;
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/payments"
                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(400, response.statusCode());
            assertTrue(
                    response.body().contains("Invalid payment details")
            );


        } finally {
            app.stop();
        }
    }

    /**
     * Verifies that a payment with a negative amount is rejected.
     */
    @Test
    void rejectsPaymentWithNegativeAmount() throws Exception{
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );
        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            String json = """
                    {
                        "paymentId": "PAY-NEGATIVE-001",
                        "amount": "-50.00",
                        "paymentMethod": "DEBIT_CARD"
                    }
                    """;
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/payments"
                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(400, response.statusCode());
            assertTrue(
                    response.body().contains("Invalid payment details")
            );
        }finally {
            app.stop();
        }

    }

    /**
     * Verifies that a payment without a payment method is rejected.
     */
    @Test
    void rejectsPaymentRequestWithMissingPaymentMethod() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            String json = """
                    {
                        "paymentId": "PAY-NO-METHOD-001",
                        "amount": "150.00"
                    }
                    """;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/payments"
                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(400, response.statusCode());
            assertTrue(
                    response.body().contains("Invalid payment details")
            );

        } finally {
            app.stop();
        }
    }
    /**
     * Verifies that malformed JSON in a payment request is rejected.
     */
    @Test
    void rejectsMalformedPaymentJson() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            String json = """
                    {
                        "paymentId": "PAY-JSON-001",
                        "amount": "150.00",
                        "paymentMethod": "DEBIT_CARD"
                    """;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port() + "/payments"
                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(400, response.statusCode());

        } finally {
            app.stop();
        }
    }


    /**
     * Verifies that malformed JSON is rejected when updating a payment
     * and that the existing payment remains unchanged.
     */
    @Test
    void rejectsMalformedJsonWhenUpdatingPayment() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Payment originalPayment = new Payment(
                "PAY-UPDATE-JSON-001",
                new BigDecimal("150.00"),
                PaymentMethod.DEBIT_CARD
        );

        originalPayment.setStatus(PaymentStatus.SUCCESSFUL);
        repository.save(originalPayment);

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            String json = """
                    {
                        "amount": "200.00",
                        "paymentMethod": "CREDIT_CARD"
                    """;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-UPDATE-JSON-001"
                    ))
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            Payment unchangedPayment = repository.findById(
                    "PAY-UPDATE-JSON-001"
            ).orElseThrow();

            assertEquals(400, response.statusCode());
            assertEquals(
                    new BigDecimal("150.00"),
                    unchangedPayment.getAmount()
            );
            assertEquals(
                    PaymentMethod.DEBIT_CARD,
                    unchangedPayment.getPaymentMethod()
            );
            assertEquals(
                    PaymentStatus.SUCCESSFUL,
                    unchangedPayment.getStatus()
            );

        } finally {
            app.stop();
        }
    }


    /**
     * Verifies that a successful payment can be refunded through the API.
     */
    @Test
    void refundsSuccessfulPayment() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();

        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Payment payment = new Payment(
                "PAY-REFUND-API-001",
                new BigDecimal("500.00"),
                PaymentMethod.CREDIT_CARD
        );

        payment.setStatus(PaymentStatus.SUCCESSFUL);
        repository.save(payment);

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-REFUND-API-001/refund"
                    ))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            Payment refundedPayment = repository
                    .findById("PAY-REFUND-API-001")
                    .orElseThrow();

            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains("\"status\":\"REFUNDED\""));
            assertEquals(PaymentStatus.REFUNDED, refundedPayment.getStatus());

        } finally {
            app.stop();
        }
    }


    /**
     * Verifies that refunding a payment that does not exist returns 404.
     */
    @Test
    void returnsNotFoundWhenRefundingNonExistingPayment() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();

        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-MISSING-REFUND-001/refund"
                    ))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(404, response.statusCode());
            assertTrue(response.body().contains("Payment not found"));

        } finally {
            app.stop();
        }
    }



    /**
     * Verifies that a pending payment can be cancelled through the API.
     */
    @Test
    void cancelsPendingPayment() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();
        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Payment payment = new Payment(
                "PAY-CANCEL-API-001",
                new BigDecimal("500.00"),
                PaymentMethod.CREDIT_CARD
        );

        repository.save(payment);

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-CANCEL-API-001/cancel"
                    ))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            Payment cancelledPayment = repository
                    .findById("PAY-CANCEL-API-001")
                    .orElseThrow();

            assertEquals(200, response.statusCode());
            assertTrue(response.body().contains("\"status\":\"CANCELLED\""));
            assertEquals(PaymentStatus.CANCELLED, cancelledPayment.getStatus());

        } finally {
            app.stop();
        }
    }
    /**
     * Verifies that cancelling a payment that does not exist returns 404.
     */
    @Test
    void returnsNotFoundWhenCancellingNonExistingPayment() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();

        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-MISSING-001/cancel"
                    ))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(404, response.statusCode());
            assertTrue(response.body().contains("Payment not found"));

        } finally {
            app.stop();
        }
    }


    /**
     * Verifies that refunding a pending payment returns 409.
     */
    @Test
    void rejectsRefundOfPendingPayment() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();

        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Payment payment = new Payment(
                "PAY-REFUND-API-002",
                new BigDecimal("500.00"),
                PaymentMethod.CREDIT_CARD
        );

        repository.save(payment);

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-REFUND-API-002/refund"
                    ))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(409, response.statusCode());
            assertTrue(response.body().contains(
                    "Only successful payments can be refunded"
            ));

            assertEquals(
                    PaymentStatus.PENDING,
                    repository.findById("PAY-REFUND-API-002")
                            .orElseThrow()
                            .getStatus()
            );

        } finally {
            app.stop();
        }
    }

    /**
     * Verifies that refunding a failed payment returns 409.
     */
    @Test
    void rejectsRefundOfFailedPayment() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();

        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Payment payment = new Payment(
                "PAY-REFUND-API-003",
                new BigDecimal("500.00"),
                PaymentMethod.CREDIT_CARD
        );

        payment.setStatus(PaymentStatus.FAILED);
        repository.save(payment);

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-REFUND-API-003/refund"
                    ))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(409, response.statusCode());
            assertTrue(response.body().contains(
                    "Only successful payments can be refunded"
            ));

            assertEquals(
                    PaymentStatus.FAILED,
                    repository.findById("PAY-REFUND-API-003")
                            .orElseThrow()
                            .getStatus()
            );

        } finally {
            app.stop();
        }
    }

    /**
     * Verifies that refunding a cancelled payment returns 409.
     */
    @Test
    void rejectsRefundOfCancelledPayment() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();

        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Payment payment = new Payment(
                "PAY-REFUND-API-004",
                new BigDecimal("500.00"),
                PaymentMethod.CREDIT_CARD
        );

        payment.setStatus(PaymentStatus.CANCELLED);
        repository.save(payment);

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-REFUND-API-004/refund"
                    ))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(409, response.statusCode());
            assertTrue(response.body().contains(
                    "Only successful payments can be refunded"
            ));

            assertEquals(
                    PaymentStatus.CANCELLED,
                    repository.findById("PAY-REFUND-API-004")
                            .orElseThrow()
                            .getStatus()
            );

        } finally {
            app.stop();
        }
    }

    /**
     * Verifies that refunding an already refunded payment returns 409.
     */

    @Test
    void rejectsDuplicateRefund() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();

        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Payment payment = new Payment(
                "PAY-REFUND-API-005",
                new BigDecimal("500.00"),
                PaymentMethod.CREDIT_CARD
        );

        payment.setStatus(PaymentStatus.SUCCESSFUL);
        repository.save(payment);
        service.refundPayment(payment);
        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-REFUND-API-005/refund"
                    ))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(409, response.statusCode());
            assertTrue(response.body().contains(
                    "Only successful payments can be refunded"
            ));

            assertEquals(
                    PaymentStatus.REFUNDED,
                    repository.findById("PAY-REFUND-API-005")
                            .orElseThrow()
                            .getStatus()
            );

        } finally {
            app.stop();
        }
    }

    /**
     * Verifies that cancelling a successful payment returns 409.
     */
    @Test
    void rejectsCancellationOfSuccessfulPayment() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();

        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Payment payment = new Payment(
                "PAY-CANCEL-API-002",
                new BigDecimal("500.00"),
                PaymentMethod.CREDIT_CARD
        );

        payment.setStatus(PaymentStatus.SUCCESSFUL);
        repository.save(payment);

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-CANCEL-API-002/cancel"
                    ))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(409, response.statusCode());
            assertTrue(response.body().contains(
                    "Only pending payments can be cancelled"
            ));

            assertEquals(
                    PaymentStatus.SUCCESSFUL,
                    repository.findById("PAY-CANCEL-API-002")
                            .orElseThrow()
                            .getStatus()
            );

        } finally {
            app.stop();
        }
    }

    /**
     * Verifies that cancelling an already cancelled payment returns 409.
     */
    @Test
    void rejectsCancellationOfAlreadyCancelledPayment() throws Exception {
        PaymentRepository repository = new InMemoryPaymentRepository();

        PaymentService service = new PaymentService(
                repository,
                payment -> PaymentStatus.SUCCESSFUL
        );

        Payment payment = new Payment(
                "PAY-CANCEL-API-003",
                new BigDecimal("500.00"),
                PaymentMethod.CREDIT_CARD
        );

        payment.setStatus(PaymentStatus.CANCELLED);
        repository.save(payment);

        Javalin app = new PaymentApi(service, repository).getApp();
        app.start(0);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + app.port()
                                    + "/payments/PAY-CANCEL-API-003/cancel"
                    ))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            HttpResponse<String> response = HttpClient.newHttpClient().send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            assertEquals(409, response.statusCode());
            assertTrue(response.body().contains(
                    "Only pending payments can be cancelled"
            ));

            assertEquals(
                    PaymentStatus.CANCELLED,
                    repository.findById("PAY-CANCEL-API-003")
                            .orElseThrow()
                            .getStatus()
            );

        } finally {
            app.stop();
        }
    }







}
