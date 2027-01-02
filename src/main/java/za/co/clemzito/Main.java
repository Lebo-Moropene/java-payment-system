
package za.co.clemzito;

import io.javalin.Javalin;
import za.co.clemzito.api.PaymentApi;
import za.co.clemzito.database.DatabaseConnection;
import za.co.clemzito.payments.JdbcPaymentRepository;
import za.co.clemzito.payments.PaymentRepository;
import za.co.clemzito.payments.PaymentService;
import za.co.clemzito.payments.PaymentStatus;

/**
 * Starts the payment application.
 */
public class Main {

    /**
     * Creates the payment dependencies and starts the API server.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        String databaseUrl = System.getenv().getOrDefault(
                "PAYMENT_DATABASE_URL",
                "jdbc:sqlite:payments.db"
        );

        String databaseUser = System.getenv("PAYMENT_DATABASE_USER");
        String databasePassword = System.getenv("PAYMENT_DATABASE_PASSWORD");

        DatabaseConnection databaseConnection =
                new DatabaseConnection(
                        databaseUrl,
                        databaseUser,
                        databasePassword
                );

        PaymentRepository repository =
                new JdbcPaymentRepository(databaseConnection);

        PaymentService paymentService =
                new PaymentService(
                        repository,
                        payment -> PaymentStatus.SUCCESSFUL
                );

        PaymentApi paymentApi =
                new PaymentApi(paymentService, repository);

        Javalin app = paymentApi.getApp();

        app.start(7000);

        System.out.println(
                "Payment API is running at http://localhost:7000"
        );
    }
}
