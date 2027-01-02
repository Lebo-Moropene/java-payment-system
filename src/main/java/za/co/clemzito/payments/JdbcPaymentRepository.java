
package za.co.clemzito.payments;

import za.co.clemzito.database.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Provides JDBC-based persistence for payments across supported databases.
 */
public class JdbcPaymentRepository implements PaymentRepository {

    private final DatabaseConnection databaseConnection;

    /**
     * Creates the payments table if it does not already exist.
     *
     * @param databaseConnection the database connection configuration
     */
    public JdbcPaymentRepository(DatabaseConnection databaseConnection) {
        if (databaseConnection == null) {
            throw new NullPointerException(
                    "Database connection cannot be null"
            );
        }

        this.databaseConnection = databaseConnection;
        createTable();
    }

    /**
     * Creates the payments table.
     */
    private void createTable() {
        String sql = """
                CREATE TABLE IF NOT EXISTS payments(
                    payment_id TEXT PRIMARY KEY,
                    amount TEXT NOT NULL,
                    payment_method TEXT NOT NULL,
                    status TEXT NOT NULL
                )
                """;

        try (Connection connection = databaseConnection.getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(sql);

        } catch (SQLException exception) {
            throw new IllegalArgumentException(
                    "Could not create payments table",
                    exception
            );
        }
    }

    /**
     * Saves a new payment.
     *
     * @param payment the payment to save
     * @throws NullPointerException if the payment is null
     * @throws IllegalArgumentException if the payment ID already exists
     * or the database operation fails
     */
    @Override
    public void save(Payment payment) {
        if (payment == null) {
            throw new NullPointerException("Payment cannot be null");
        }

        String sql = """
                INSERT INTO payments (payment_id, amount, payment_method, status)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, payment.getPaymentId());
            statement.setString(2, payment.getAmount().toPlainString());
            statement.setString(3, payment.getPaymentMethod().name());
            statement.setString(4, payment.getStatus().name());

            statement.executeUpdate();

        } catch (SQLException exception) {
            if (isDuplicatePaymentId(exception)) {
                throw new IllegalArgumentException(
                        "Payment ID already exists: " + payment.getPaymentId(),
                        exception
                );
            }

            throw new IllegalArgumentException(
                    "Could not save payment",
                    exception
            );
        }
    }

    /**
     * Updates an existing payment.
     *
     * @param payment the payment containing the updated values
     * @throws NullPointerException if the payment is null
     * @throws IllegalArgumentException if the payment does not exist
     * or the database operation fails
     */
    @Override
    public void update(Payment payment) {
        if (payment == null) {
            throw new NullPointerException("Payment cannot be null");
        }

        String sql = """
                UPDATE payments
                SET amount = ?, payment_method = ?, status = ?
                WHERE payment_id = ?
                """;

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, payment.getAmount().toPlainString());
            statement.setString(2, payment.getPaymentMethod().name());
            statement.setString(3, payment.getStatus().name());
            statement.setString(4, payment.getPaymentId());

            int updatedRows = statement.executeUpdate();

            if (updatedRows == 0) {
                throw new IllegalArgumentException(
                        "Payment does not exist: " + payment.getPaymentId()
                );
            }

        } catch (SQLException exception) {
            throw new IllegalArgumentException(
                    "Could not update payment",
                    exception
            );
        }
    }

    /**
     * Finds a payment using its unique ID.
     *
     * @param paymentId the payment ID to search for
     * @return an optional containing the payment if found
     */
    @Override
    public Optional<Payment> findById(String paymentId) {
        String sql = """
                SELECT payment_id, amount, payment_method, status
                FROM payments
                WHERE payment_id = ?
                """;

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, paymentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }

                return Optional.of(mapPayment(resultSet));
            }

        } catch (SQLException exception) {
            throw new IllegalArgumentException(
                    "Could not find payment",
                    exception
            );
        }
    }

    /**
     * Retrieves all stored payments.
     *
     * @return a list containing all payments
     */
    @Override
    public List<Payment> findAll() {
        String sql = """
                SELECT payment_id, amount, payment_method, status
                FROM payments
                """;

        List<Payment> payments = new ArrayList<>();

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                payments.add(mapPayment(resultSet));
            }

            return payments;

        } catch (SQLException exception) {
            throw new IllegalArgumentException(
                    "Could not retrieve payments",
                    exception
            );
        }
    }

    /**
     * Retrieves payments matching a specified status.
     *
     * @param status the payment status used to filter payments
     * @return a list of matching payments
     * @throws NullPointerException if the status is null
     */
    @Override
    public List<Payment> findByStatus(PaymentStatus status) {
        if (status == null) {
            throw new NullPointerException(
                    "Payment status cannot be null"
            );
        }

        String sql = """
                SELECT payment_id, amount, payment_method, status
                FROM payments
                WHERE status = ?
                """;

        List<Payment> payments = new ArrayList<>();

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status.name());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    payments.add(mapPayment(resultSet));
                }
            }

            return payments;

        } catch (SQLException exception) {
            throw new IllegalArgumentException(
                    "Could not retrieve payments by status",
                    exception
            );
        }
    }

    /**
     * Converts a database row into a Payment object.
     *
     * @param resultSet the result set containing payment data
     * @return the mapped payment
     * @throws SQLException if a database value cannot be read
     */
    private Payment mapPayment(ResultSet resultSet) throws SQLException {
        Payment payment = new Payment(
                resultSet.getString("payment_id"),
                new BigDecimal(resultSet.getString("amount")),
                PaymentMethod.valueOf(
                        resultSet.getString("payment_method")
                )
        );

        payment.setStatus(
                PaymentStatus.valueOf(resultSet.getString("status"))
        );

        return payment;
    }

    /**
     * Checks whether a database exception represents a duplicate key.
     *
     * @param exception the database exception to inspect
     * @return true if the exception represents a duplicate key
     */
    private boolean isDuplicatePaymentId(SQLException exception) {
        SQLException current = exception;

        while (current != null) {
            if ("23505".equals(current.getSQLState())) {
                return true;
            }

            if (current.getMessage() != null
                    && current.getMessage().contains("UNIQUE constraint failed")) {
                return true;
            }

            current = current.getNextException();
        }

        return false;
    }
}
