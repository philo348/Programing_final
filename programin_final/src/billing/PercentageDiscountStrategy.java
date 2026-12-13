package billing;

// Applies a percentage discount (e.g., 10 for 10% off)
public class PercentageDiscountStrategy implements DiscountStrategy {
    private static final long serialVersionUID = 1L;

    private final double percentage;

    public PercentageDiscountStrategy(double percentage) {
        if (!Double.isFinite(percentage) || percentage < 0 || percentage > 100) {
            throw new IllegalArgumentException("Percentage must be between 0 and 100.");
        }
        this.percentage = percentage;
    }

    public double getPercentage() {
        return percentage;
    }

    @Override
    public double calculateDiscount(double subtotal) {
        return subtotal * (percentage / 100.0);
    }
}
