package billing;

// applies insurance coverage percentage up to an optional maximum cap
public class InsuranceDiscountStrategy implements DiscountStrategy {
    private static final long serialVersionUID = 1L;

    private final double coveragePercentage;
    private final double maxCoverage;

    public InsuranceDiscountStrategy(double coveragePercentage, double maxCoverage) {
        if (!Double.isFinite(coveragePercentage) || coveragePercentage < 0 || coveragePercentage > 100) {
            throw new IllegalArgumentException("Coverage percentage must be between 0 and 100.");
        }
        if (!Double.isFinite(maxCoverage) || maxCoverage < 0) {
            throw new IllegalArgumentException("Max coverage cannot be negative.");
        }
        this.coveragePercentage = coveragePercentage;
        this.maxCoverage = maxCoverage;
    }

    public double getCoveragePercentage() {
        return coveragePercentage;
    }

    public double getMaxCoverage() {
        return maxCoverage;
    }

    @Override
    public double calculateDiscount(double subtotal) {
        double covered = subtotal * (coveragePercentage / 100.0);
        return Math.min(covered, maxCoverage);
    }
}
