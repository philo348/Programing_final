package billing;

import java.io.Serializable;
import java.time.LocalDateTime;

// Represents a single payment transaction made toward an invoice (SRP)
public class Payment implements Serializable {
    private static final long serialVersionUID = 1L;

    private String paymentId;
    private double amount;
    private String method;
    private LocalDateTime timestamp;

    public Payment(String paymentId, double amount, String method, LocalDateTime timestamp) {
        if (paymentId == null || paymentId.trim().isEmpty()) {
            throw new IllegalArgumentException("Payment ID cannot be empty.");
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than 0.");
        }
        if (method == null || method.trim().isEmpty()) {
            throw new IllegalArgumentException("Payment method cannot be empty.");
        }
        if (timestamp == null) {
            throw new IllegalArgumentException("Timestamp cannot be null.");
        }
        this.paymentId = paymentId.trim();
        this.amount = amount;
        this.method = method.trim();
        this.timestamp = timestamp;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public double getAmount() {
        return amount;
    }

    public String getMethod() {
        return method;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return paymentId + " | Amount: " + amount + " | Method: " + method + " | Time: " + timestamp;
    }
}
