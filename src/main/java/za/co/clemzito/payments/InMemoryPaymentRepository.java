
package za.co.clemzito.payments;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public class InMemoryPaymentRepository implements PaymentRepository {

    /*
     * In-memory repository for storing and retrieving payments.
     */
    private final Map<String, Payment> payments = new HashMap<>();

    /*
     * Saves a payment using its unique payment ID.
     */
    @Override
    public void save(Payment payment) {
        Objects.requireNonNull(payment, "Payment cannot be null");

        if (payments.containsKey(payment.getPaymentId())) {
            throw new IllegalArgumentException(
                    "Payment ID already exists: " + payment.getPaymentId()
            );
        }

        payments.put(payment.getPaymentId(), payment);
    }

    /**
     * Updates an existing payment in memory.
     *
     * @param payment the payment containing the updated values
     * @throws NullPointerException if the payment is null
     * @throws IllegalArgumentException if the payment does not exist
     */

    @Override
    public void update(Payment payment){
        Objects.requireNonNull(payment, "Payment cannot be null");

        if(!payments.containsKey(payment.getPaymentId())){
            throw new IllegalArgumentException(
                    "Payment does not exist: " + payment.getPaymentId()
            );
        }

        payments.put(payment.getPaymentId(), payment);
    }



    /**
     * Finds a payment by its ID.
     */
    @Override
    public Optional<Payment> findById(String paymentId) {
        return Optional.ofNullable(payments.get(paymentId));
    }

    /*
     * Retrieves all stored payments.
     */
    @Override
    public List<Payment> findAll() {
        return List.copyOf(payments.values());
    }

    /**
     * Summary: Retrieves payments matching the specified status from memory.
     *
     * @param status the payment status used to filter payments
     * @return a list of matching payments
     */
    @Override
    public List<Payment> findByStatus(PaymentStatus status) {
        Objects.requireNonNull(status, "Payment status cannot be null");

        return payments.values()
                .stream()
                .filter(payment -> payment.getStatus() == status)
                .collect(Collectors.toList());
    }
}
