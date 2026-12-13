package billing;

import java.io.Serializable;

// represents one billable line item on an invoice
public class InvoiceItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private String description;
    private int quantity;
    private double unitPrice;

    public InvoiceItem(String description, int quantity, double unitPrice) {
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Description cannot be empty.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0.");
        }
        if (!Double.isFinite(unitPrice) || unitPrice < 0 || !Double.isFinite(unitPrice * quantity)) {
            throw new IllegalArgumentException("Unit price cannot be negative.");
        }
        this.description = description.trim();
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public double getAmount() {
        return quantity * unitPrice;
    }

    public String getDescription() {
        return description;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    @Override
    public String toString() {
        return description + " | Qty: " + quantity + " | Unit Price: " + unitPrice + " | Amount: " + getAmount();
    }
}
