
package za.co.clemzito.payments;

import java.util.List;
import java.util.Optional;

/**
 * Defines the operations for saving and retrieving payments.
 */
public interface PaymentRepository {

    /**
     * Saves a new payment.
     *
     * @param payment the payment to save
     */
    void save(Payment payment);

    /**
     * Updates an existing payment.
     *
     * @param payment the payment containing the updated values
     * @throws NullPointerException if the payment is null
     * @throws IllegalArgumentException if the payment does not exist
     */
    void update(Payment payment);

    /**
     * Finds a payment using its unique identifier.
     *
     * @param paymentId the payment identifier
     * @return an optional containing the payment if found
     */
    Optional<Payment> findById(String paymentId);

    /**
     * Retrieves all saved payments.
     *
     * @return a list of all payments
     */
    List<Payment> findAll();

    /**
     * Retrieves all payments matching the specified status.
     *
     * @param status the payment status used to filter payments
     * @return a list of payments matching the specified status
     */
    List<Payment> findByStatus(PaymentStatus status);
}
