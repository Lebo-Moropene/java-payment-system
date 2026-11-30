
package za.co.clemzito.payments;

import java.util.List;
import java.util.Optional;

/**
 * Defines the operations for saving and retrieving payments.
 */
public interface PaymentRepository {

    void save(Payment payment);


    /**
     *  Updates an existing payment
     *
     * @param payment the payment containing the updated values
     * @throws NullPointerException if the payment is null
     *@throws IllegalArgumentException if the payment does not exist
     */
    void update(Payment payment);

    Optional<Payment> findById(String paymentId);

    List<Payment> findAll();

    /**
     * Summary: Retrieves all payments matching the specified payment status.
     *
     * @param status the payment status used to filter payments
     * @return a list of payments matching the specified status
     */
    List<Payment> findByStatus(PaymentStatus status);
}
