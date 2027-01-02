
package za.co.clemzito.payments;

import za.co.clemzito.database.DatabaseConnection;

/**
 * Provides SQLite payment persistence using the shared JDBC implementation.
 */
public class SqlitePaymentRepository extends JdbcPaymentRepository {

    /**
     * Creates a SQLite payment repository.
     *
     * @param databaseUrl the SQLite JDBC database URL
     */
    public SqlitePaymentRepository(String databaseUrl) {
        super(new DatabaseConnection(databaseUrl));
    }
}
