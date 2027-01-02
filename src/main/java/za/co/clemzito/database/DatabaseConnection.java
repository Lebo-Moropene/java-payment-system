
package za.co.clemzito.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

public class DatabaseConnection {

    private final String databaseUrl;
    private final String username;
    private final String password;

    /**
     * Creates a database connection configuration without credentials.
     *
     * @param databaseUrl the JDBC database URL
     */
    public DatabaseConnection(String databaseUrl) {
        this(databaseUrl, null, null);
    }

    /**
     * Creates a database connection configuration with optional credentials.
     *
     * @param databaseUrl the JDBC database URL
     * @param username the database username
     * @param password the database password
     */
    public DatabaseConnection(
            String databaseUrl,
            String username,
            String password
    ) {
        this.databaseUrl = Objects.requireNonNull(
                databaseUrl,
                "Database URL cannot be null"
        );
        this.username = username;
        this.password = password;
    }

    /**
     * Opens a connection using the configured JDBC URL and credentials.
     *
     * @return an open database connection
     * @throws SQLException if the connection cannot be established
     */
    public Connection getConnection() throws SQLException {
        if (username == null && password == null) {
            return DriverManager.getConnection(databaseUrl);
        }

        return DriverManager.getConnection(databaseUrl, username, password);
    }
}
