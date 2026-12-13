package billing;

// default (no dicount)
public class NoDiscountStrategy implements DiscountStrategy {
    private static final long serialVersionUID = 1L;

    @Override
    public double calculateDiscount(double subtotal) {
        return 0.0;
    }
}
