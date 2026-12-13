package billing;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// represents patient invoice, items, payments, discount strategy, and payment status
public class Invoice implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final double EPSILON = 0.0001;

    private String invoiceId;
    private String patientId;
    private LocalDateTime createdAt;
    private List<InvoiceItem> items;
    private List<Payment> payments;
    private double discount;
    private DiscountStrategy discountStrategy;
    private String status;

    public Invoice(String invoiceId, String patientId, LocalDateTime createdAt) {
        if (invoiceId == null || invoiceId.trim().isEmpty()) {
            throw new IllegalArgumentException("Invoice ID cannot be empty.");
        }
        if (patientId == null || patientId.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient ID cannot be empty.");
        }
        if (createdAt == null) {
            throw new IllegalArgumentException("Created timestamp cannot be null.");
        }
        this.invoiceId = invoiceId.trim();
        this.patientId = patientId.trim();
        this.createdAt = createdAt;
        this.items = new ArrayList<>();
        this.payments = new ArrayList<>();
        this.discount = 0.0;
        this.discountStrategy = new NoDiscountStrategy();
        this.status = "UNPAID";
    }

    public void addItem(InvoiceItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Invoice item cannot be null.");
        }
        if (!Double.isFinite(getSubtotal() + item.getAmount()))
            throw new IllegalArgumentException("Invoice total is too large.");
        items.add(item);
        try {
            recalculateDiscount();
        } catch (RuntimeException failure) {
            items.remove(items.size() - 1);
            throw failure;
        }
        updateStatus();
    }

    public void setDiscount(double discount) {
        double subtotal = getSubtotal();
        if (!Double.isFinite(discount) || discount < 0 || discount > subtotal || subtotal - discount + EPSILON < getAmountPaid()) {
            throw new IllegalArgumentException(
                    "Discount must be between 0 and subtotal (" + subtotal + ").");
        }
        this.discountStrategy = new FixedDiscountStrategy(discount);
        this.discount = discount;
        updateStatus();
    }

    public void setDiscountStrategy(DiscountStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("Discount strategy cannot be null.");
        }
        DiscountStrategy previous = this.discountStrategy;
        this.discountStrategy = strategy;
        try {
            recalculateDiscount();
        } catch (RuntimeException failure) {
            this.discountStrategy = previous;
            throw failure;
        }
        updateStatus();
    }

    public DiscountStrategy getDiscountStrategy() {
        return discountStrategy;
    }

    public double getSubtotal() {
        double subtotal = 0.0;
        for (int i = 0; i < items.size(); i++) {
            subtotal += items.get(i).getAmount();
        }
        return subtotal;
    }

    public double getTotal() {
        double total = getSubtotal() - getDiscount();
        return total < 0 ? 0.0 : total;
    }

    public double getAmountPaid() {
        double paid = 0.0;
        for (int i = 0; i < payments.size(); i++) {
            paid += payments.get(i).getAmount();
        }
        return paid;
    }

    public double getRemainingBalance() {
        double remaining = getTotal() - getAmountPaid();
        return Math.abs(remaining) < EPSILON ? 0.0 : remaining;
    }

    public void addPayment(Payment payment) {
        if (payment == null) {
            throw new IllegalArgumentException("Payment cannot be null.");
        }
        if (payment.getAmount() <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than 0.");
        }
        double remaining = getRemainingBalance();
        if (payment.getAmount() > remaining + EPSILON) {
            throw new IllegalArgumentException(
                    "Payment amount (" + payment.getAmount()
                            + ") exceeds remaining balance (" + remaining + ").");
        }
        payments.add(payment);
        updateStatus();
    }

    private void recalculateDiscount() {
        double subtotal = getSubtotal();
        double calculated = discountStrategy.calculateDiscount(subtotal);
        if (!Double.isFinite(calculated) || Math.max(0, subtotal - calculated) + EPSILON < getAmountPaid())
            throw new IllegalArgumentException("Invalid discount or total below payments.");
        if (calculated < 0) {
            calculated = 0.0;
        } else if (calculated > subtotal) {
            calculated = subtotal;
        }
        // Keep percentage and insurance discounts payable in whole piastres.
        this.discount = Math.min(subtotal, java.math.BigDecimal.valueOf(calculated)
                .setScale(2, java.math.RoundingMode.HALF_UP).doubleValue());
    }

    private void updateStatus() {
        double paid = getAmountPaid();
        double remaining = getRemainingBalance();

        if (remaining <= EPSILON && !items.isEmpty()) {
            status = "PAID";
        } else if (paid <= EPSILON) {
            status = "UNPAID";
        } else {
            status = "PARTIALLY_PAID";
        }
    }

    // ---- Getters ----

    public String getInvoiceId() {
        return invoiceId;
    }

    public String getPatientId() {
        return patientId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<InvoiceItem> getItems() {
        return new ArrayList<>(items);
    }

    public List<Payment> getPayments() {
        return new ArrayList<>(payments);
    }

    public double getDiscount() {
        return discount;
    }

    public String getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return "Invoice[" + invoiceId + " | Patient: " + patientId + " | Subtotal: " + getSubtotal() + " | Discount: " + getDiscount() + " | Total: " + getTotal() + " | Paid: " + getAmountPaid() + " | Remaining: " + getRemainingBalance() + " | Status: " + status + "]";
    }
}
