package billing;

// apply discount
public class FixedDiscountStrategy implements DiscountStrategy {
    private static final long serialVersionUID = 1L;

    private final double discountAmount;

    public FixedDiscountStrategy(double discountAmount) {
        if (!Double.isFinite(discountAmount) || discountAmount < 0) {
            throw new IllegalArgumentException("Discount cannot be negative.");
        }
        this.discountAmount = discountAmount;
    }

    public double getDiscountAmount() {
        return discountAmount;
    }

    @Override
    public double calculateDiscount(double subtotal) {
        return Math.min(discountAmount, subtotal);
    }
}
