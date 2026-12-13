package billing;

import java.io.Serializable;

// strategy interface for calculating invoice discounts
public interface DiscountStrategy extends Serializable {
    double calculateDiscount(double subtotal);
}
