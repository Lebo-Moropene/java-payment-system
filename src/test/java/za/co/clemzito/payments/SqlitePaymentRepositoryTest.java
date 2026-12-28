package za.co.clemzito.payments;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;


public class SqlitePaymentRepositoryTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldFindPaymentAfterReopeningRepository(){
        String databaseUrl = "jdbc:sqlite:"
                + tempDir.resolve("payments.db").toAbsolutePath();

        Payment payment = new Payment(
                "PAY-301",
                new BigDecimal("350.00"),
                PaymentMethod.CREDIT_CARD
        );

        SqlitePaymentRepository firstRepository =
                new SqlitePaymentRepository(databaseUrl);

        firstRepository.save(payment);

        SqlitePaymentRepository secondRepository =
                new SqlitePaymentRepository(databaseUrl);

        Payment retrievePayment = secondRepository
                .findById("PAY-301")
                .orElseThrow();

        assertEquals("PAY-301", retrievePayment.getPaymentId());
        assertEquals(new BigDecimal("350.00"), retrievePayment.getAmount());
        assertEquals(PaymentMethod.CREDIT_CARD, retrievePayment.getPaymentMethod());
        assertEquals(PaymentStatus.PENDING, retrievePayment.getStatus());

    }

    @Test
    void shouldRestorePaymentsStatusWhenRetrievedFromDatabase(){
        String databaseUrl = "jdbc:sqlite:"
                + tempDir.resolve("status-test.db").toAbsolutePath();

        SqlitePaymentRepository repository =
                new SqlitePaymentRepository(databaseUrl);

        Payment payment = new Payment(
                "PAY-302",
                new BigDecimal("250.00"),
                PaymentMethod.DEBIT_CARD
        );
         payment.setStatus(PaymentStatus.SUCCESSFUL);
         repository.save(payment);

         Payment retrievedPayment = repository.findById("PAY-302")
                 .orElseThrow();
         assertEquals(PaymentStatus.SUCCESSFUL, retrievedPayment.getStatus());
    }

    /**
     *Verifies that an existing payment can be updated and rejected
     */
    @Test
    void shouldUpdateExistingPayment(){
        String databaseUrl = "jdbc:sqlite:"
                + tempDir.resolve("update-test.db").toAbsolutePath();

        SqlitePaymentRepository repository =
                new SqlitePaymentRepository(databaseUrl);

        Payment payment = new Payment(
                "PAY-401",
                new BigDecimal("150.00"),
                PaymentMethod.CREDIT_CARD
        );

        repository.save(payment);

        payment.setStatus(PaymentStatus.SUCCESSFUL);
        repository.update(payment);

        SqlitePaymentRepository reopenedRepository =
                new SqlitePaymentRepository(databaseUrl);

        Payment updatedPayment = reopenedRepository
                .findById("PAY-401")
                .orElseThrow();

        assertEquals(PaymentStatus.SUCCESSFUL, updatedPayment.getStatus());
        assertEquals("PAY-401", updatedPayment.getPaymentId());
    }

    /**
     * Verifies that updating a null payment is rejected
    */
    @Test
    void shouldRejectedNullPaymentWhenUpdating(){
        String databaseUrl = "jdbc:sqlite:"
                + tempDir.resolve("null-update-test.db").toAbsolutePath();

        SqlitePaymentRepository repository =
                new SqlitePaymentRepository(databaseUrl);

        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> repository.update(null)
        );

        assertEquals("Payment cannot be null", exception.getMessage());
    }

    /**
     * Verifies that updating a payment that does not exist is rejected
     */
    @Test
    void shouldRejectUpdateForNonExistingPayment(){
        String databaseUrl = "jdbc:sqlite:"
                + tempDir.resolve("missing-update-test.db").toAbsolutePath();

        SqlitePaymentRepository repository =
                new SqlitePaymentRepository(databaseUrl);

        Payment payment = new Payment(
                "PAY-999",
                new BigDecimal("200.00"),
                PaymentMethod.DEBIT_CARD
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> repository.update(payment)
        );

        assertEquals("Payment does not exist: PAY-999", exception.getMessage());
    }

    /**
     * Verifies that cancelling a payment is persisted in SQLite.
     */
    @Test
    void shouldPersistCancelledPaymentAfterReopeningRepository() {
        String databaseUrl = "jdbc:sqlite:"
                + tempDir.resolve("cancelled-payment.db").toAbsolutePath();

        SqlitePaymentRepository repository =
                new SqlitePaymentRepository(databaseUrl);

        Payment payment = new Payment(
                "PAY-CANCEL-005",
                new BigDecimal("500.00"),
                PaymentMethod.CREDIT_CARD
        );

        repository.save(payment);

        PaymentService service = new PaymentService(
                repository,
                processedPayment -> PaymentStatus.SUCCESSFUL
        );

        service.cancelPayment(payment);

        SqlitePaymentRepository reopenedRepository =
                new SqlitePaymentRepository(databaseUrl);

        Payment cancelledPayment = reopenedRepository
                .findById("PAY-CANCEL-005")
                .orElseThrow();

        assertEquals(
                PaymentStatus.CANCELLED,
                cancelledPayment.getStatus()
        );
    }


    /**
     * Verifies that refunding a payment is persisted in SQLite.
     */
    @Test
    void shouldPersistRefundedPaymentAfterReopeningRepository() {
        String databaseUrl = "jdbc:sqlite:"
                + tempDir.resolve("refunded-payment.db").toAbsolutePath();

        SqlitePaymentRepository repository =
                new SqlitePaymentRepository(databaseUrl);

        Payment payment = new Payment(
                "PAY-REFUND-006",
                new BigDecimal("500.00"),
                PaymentMethod.CREDIT_CARD
        );

        payment.setStatus(PaymentStatus.SUCCESSFUL);
        repository.save(payment);

        PaymentService service = new PaymentService(
                repository,
                processedPayment -> PaymentStatus.SUCCESSFUL
        );

        service.refundPayment(payment);

        SqlitePaymentRepository reopenedRepository =
                new SqlitePaymentRepository(databaseUrl);

        Payment refundedPayment = reopenedRepository
                .findById("PAY-REFUND-006")
                .orElseThrow();

        assertEquals(
                PaymentStatus.REFUNDED,
                refundedPayment.getStatus()
        );
    }



}
