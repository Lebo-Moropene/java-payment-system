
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

public class SqlitePaymentRepository implements PaymentRepository {

    private final DatabaseConnection databaseConnection;

    public SqlitePaymentRepository(String databaseUrl) {
        this.databaseConnection = new DatabaseConnection(databaseUrl);
        createTable();
    }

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
            if (exception.getMessage() != null
                    && exception.getMessage().contains("UNIQUE constraint failed")) {
                throw new IllegalArgumentException(
                        "Payment ID already exists: " + payment.getPaymentId(),
                        exception
                );
            }

            throw new IllegalArgumentException("Could not save payment", exception);
        }
    }

    /**
     * Updates an existing payment in the database.
     *
     * @param payment the payment containing the updated values
     * @throws NullPointerException if the payment is null
     * @throws IllegalArgumentException if the payment does not exist
     * or the database update fails
     */

    @Override
    public void update(Payment payment){
        if(payment == null){
            throw new NullPointerException("Payment cannot be null");

        }

        String sql = """
                UPDATE payments
                SET amount = ?, payment_method = ?, status = ?
                WHERE payment_id = ?
                """;

        try(Connection connection = databaseConnection.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)){

            statement.setString(1, payment.getAmount().toPlainString());
            statement.setString(2, payment.getPaymentMethod().name());
            statement.setString(3, payment.getStatus().name());
            statement.setString(4,payment.getPaymentId());

            int updatedRows = statement.executeUpdate();

            if(updatedRows == 0 ){
                throw new IllegalArgumentException(
                        "Payment does not exist: " + payment.getPaymentId()
                );
            }

        }catch (SQLException exception){
            throw new IllegalArgumentException(
                    "Could not update payment",
                    exception
            );
        }

    }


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

                Payment payment = new Payment(
                        resultSet.getString("payment_id"),
                        new BigDecimal(resultSet.getString("amount")),
                        PaymentMethod.valueOf(
                                resultSet.getString("payment_method")
                        )
                );

                payment.setStatus(
                        PaymentStatus.valueOf(
                                resultSet.getString("status")
                        )
                );

                return Optional.of(payment);
            }

        } catch (SQLException exception) {
            throw new IllegalArgumentException(
                    "Could not find payment",
                    exception
            );
        }
    }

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
                Payment payment = new Payment(
                        resultSet.getString("payment_id"),
                        new BigDecimal(resultSet.getString("amount")),
                        PaymentMethod.valueOf(
                                resultSet.getString("payment_method")
                        )
                );

                payment.setStatus(
                        PaymentStatus.valueOf(
                                resultSet.getString("status")
                        )
                );

                payments.add(payment);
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
     * Summary: Retrieves payments matching the specified status from SQLite.
     *
     * @param status the payment status used to filter payments
     * @return a list of matching payments
     */
    @Override
    public List<Payment> findByStatus(PaymentStatus status) {

        if (status == null) {
            throw new NullPointerException("Payment status cannot be null");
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

                    Payment payment = new Payment(
                            resultSet.getString("payment_id"),
                            new BigDecimal(resultSet.getString("amount")),
                            PaymentMethod.valueOf(
                                    resultSet.getString("payment_method")
                            )
                    );

                    payment.setStatus(
                            PaymentStatus.valueOf(
                                    resultSet.getString("status")
                            )
                    );

                    payments.add(payment);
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
}
