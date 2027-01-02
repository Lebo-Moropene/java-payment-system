
package za.co.clemzito.database;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DatabaseConnectionTest {

    @TempDir
    Path tempDir;

    /**
     * Verifies that a connection to a temporary SQLite database can be opened.
     */
    @Test
    void shouldOpenConnectionToSqliteDatabse() throws SQLException {
        String databaseUrl = "jdbc:sqlite:"
                + tempDir.resolve("payment.db").toAbsolutePath();

        DatabaseConnection databaseConnection =
                new DatabaseConnection(databaseUrl);

        try (Connection connection = databaseConnection.getConnection()) {
            assertNotNull(connection);
            assertFalse(connection.isClosed());
        }
    }

    /**
     * Verifies that PostgreSQL connections work with database credentials.
     */
    @Test
    void shouldOpenConnectionToPostgresqlDatabaseUsingCredentials()
            throws SQLException {

        String databaseUrl = System.getenv("PAYFLOW_TEST_DATABASE_URL");
        String username = System.getenv("PAYFLOW_TEST_DATABASE_USER");
        String password = System.getenv("PAYFLOW_TEST_DATABASE_PASSWORD");

        Assumptions.assumeTrue(
                databaseUrl != null && username != null && password != null,
                "PostgreSQL test environment variables must be configured"
        );

        DatabaseConnection databaseConnection =
                new DatabaseConnection(databaseUrl, username, password);

        try (Connection connection = databaseConnection.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT current_database(), current_user"
             )) {

            assertNotNull(connection);
            assertFalse(connection.isClosed());

            assertTrue(resultSet.next());

            assertEquals("payflow_test", resultSet.getString(1));
            assertEquals("payflow_user", resultSet.getString(2));
        }
    }
}
