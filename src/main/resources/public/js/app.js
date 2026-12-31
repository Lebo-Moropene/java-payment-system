
/**
 * Checks the health of the Java Payment System API
 * and displays the result on the homepage.
 */
async function checkApiHealth() {
    const healthStatus = document.getElementById("health-status");

    try {
        const response = await fetch("/health");

        if (!response.ok) {
            throw new Error("API health check failed");
        }

        const result = await response.json();

        if (result.status !== "UP") {
            throw new Error("API is not healthy");
        }

        healthStatus.textContent = "API Status: Online";
        healthStatus.classList.remove("offline");
        healthStatus.classList.add("online");

    } catch (error) {
        healthStatus.textContent = "API Status: Unavailable";
        healthStatus.classList.remove("online");
        healthStatus.classList.add("offline");
    }
}


/**
 * Retrieves payment records from the backend
 * and displays them in the Payments Explorer.
 */
async function loadPayments() {
    const paymentsMessage = document.getElementById("payments-message");
    const paymentsList = document.getElementById("payments-list");

    paymentsMessage.textContent = "Loading payments...";
    paymentsList.innerHTML = "";

    try {
        const response = await fetch("/payments");

        if (!response.ok) {
            throw new Error("Unable to retrieve payments");
        }

        const payments = await response.json();

        if (payments.length === 0) {
            paymentsMessage.textContent = "No payments found yet.";
            return;
        }

        paymentsMessage.textContent = `${payments.length} payment(s) found.`;

        payments.forEach(payment => {
            const paymentCard = document.createElement("div");

            paymentCard.textContent =
                `Payment ID: ${payment.paymentId} | Status: ${payment.status}`;

            paymentsList.appendChild(paymentCard);
        });

    } catch (error) {
        paymentsMessage.textContent =
            "Unable to load payments. Please try again.";
    }
}


/**
 * Submits a new payment to the backend
 * and refreshes the Payments Explorer after success.
 */
async function createPayment(event) {
    event.preventDefault();

    const paymentForm = document.getElementById("create-payment-form");
    const paymentMessage = document.getElementById("create-payment-message");

    const payment = {
        paymentId: paymentForm.elements.paymentId.value.trim(),
        amount: paymentForm.elements.amount.value,
        paymentMethod: paymentForm.elements.paymentMethod.value
    };

    paymentMessage.textContent = "Processing payment...";

    try {
        const response = await fetch("/payments", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(payment)
        });

        const result = await response.json();

        if (!response.ok) {
            throw new Error(result.error || "Payment could not be processed.");
        }

        paymentMessage.textContent =
            `Payment ${result.paymentId} processed successfully. Status: ${result.status}.`;

        paymentForm.reset();

        await loadPayments();

    } catch (error) {
        paymentMessage.textContent =
            error.message || "Unable to process payment. Please try again.";
    }
}


/**
 * Registers homepage actions when the page has loaded.
 */
document.addEventListener("DOMContentLoaded", () => {
    checkApiHealth();

    document.getElementById("load-payments")
        .addEventListener("click", loadPayments);

    document.getElementById("create-payment-form")
        .addEventListener("submit", createPayment);
});