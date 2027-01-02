
package za.co.clemzito.payments;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import za.co.clemzito.database.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for the JDBC payment repository.
 */
public class JdbcPaymentRepositoryTest {

    /**
     * Verifies that a payment can be saved and retrieved from PostgreSQL.
     */
    @Test
    void shouldSaveAndRetrievePaymentFromPostgresql() throws SQLException {

        String databaseUrl = System.getenv("PAYFLOW_TEST_DATABASE_URL");
        String username = System.getenv("PAYFLOW_TEST_DATABASE_USER");
        String password = System.getenv("PAYFLOW_TEST_DATABASE_PASSWORD");

        Assumptions.assumeTrue(
                databaseUrl != null && username != null && password != null,
                "PostgreSQL test environment variables must be configured"
        );

        DatabaseConnection databaseConnection =
                new DatabaseConnection(databaseUrl, username, password);

        JdbcPaymentRepository repository =
                new JdbcPaymentRepository(databaseConnection);

        String paymentId = "PAY-PG-" + UUID.randomUUID();

        Payment payment = new Payment(
                paymentId,
                new BigDecimal("350.00"),
                PaymentMethod.CREDIT_CARD
        );

        repository.save(payment);

        Optional<Payment> retrievedPayment =
                repository.findById(paymentId);

        assertTrue(retrievedPayment.isPresent());
        assertEquals(paymentId, retrievedPayment.get().getPaymentId());
        assertEquals(
                new BigDecimal("350.00"),
                retrievedPayment.get().getAmount()
        );
        assertEquals(
                PaymentMethod.CREDIT_CARD,
                retrievedPayment.get().getPaymentMethod()
        );
    }
}
