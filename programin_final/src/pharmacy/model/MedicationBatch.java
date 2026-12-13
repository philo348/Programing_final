package pharmacy.model;

import java.time.LocalDate;

public class MedicationBatch {
    private String medicationName;
    private double price;
    private int count;
    private int batchCount;
    private LocalDate expirationDate;
    private int temperature;

    public MedicationBatch(String medicationName, double price, int count,
                           int batchCount, LocalDate expirationDate, int temperature) {
        setMedicationName(medicationName);
        setPrice(price);
        setCount(count);
        setBatchCount(batchCount);
        setExpirationDate(expirationDate);
        setTemperature(temperature);
    }

    public String getMedicationName() {
        return medicationName;
    }

    public void setMedicationName(String medicationName) {
        if (medicationName == null || medicationName.trim().isEmpty() ||
                medicationName.contains(",") || medicationName.contains("\n") || medicationName.contains("\r")) {
            throw new IllegalArgumentException("Invalid medication name for CSV storage.");
        }
        this.medicationName = medicationName.trim();
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        if (!Double.isFinite(price) || price < 0) {
            throw new IllegalArgumentException("Price cannot be negative.");
        }
        this.price = price;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("Count cannot be negative.");
        }
        this.count = count;
    }

    public int getBatchCount() {
        return batchCount;
    }

    public void setBatchCount(int batchCount) {
        if (batchCount < 0) {
            throw new IllegalArgumentException("Batch count cannot be negative.");
        }
        this.batchCount = batchCount;
    }

    public LocalDate getExpirationDate() {
        return expirationDate;
    }

    public void setExpirationDate(LocalDate expirationDate) {
        if (expirationDate == null) {
            throw new IllegalArgumentException("Expiration date cannot be null.");
        }
        this.expirationDate = expirationDate;
    }

    public int getTemperature() {
        return temperature;
    }

    public void setTemperature(int temperature) {
        this.temperature = temperature;
    }

    public boolean isExpired() {
        return expirationDate.isBefore(LocalDate.now());
    }

    // Converts this batch to a comma-delimited line
    public String toCsvLine() {
        return medicationName + "," + price + "," + count + ","
                + batchCount + "," + expirationDate + "," + temperature;
    }

    // Creates a MedicationBatch from a comma-delimited line
    public static MedicationBatch fromCsvLine(String line) {
        String[] parts = line.split(",");
        if (parts.length != 6) {
            throw new IllegalArgumentException("Invalid CSV line: " + line);
        }
        String name = parts[0].trim();
        double price = Double.parseDouble(parts[1].trim());
        int count = Integer.parseInt(parts[2].trim());
        int batchCount = Integer.parseInt(parts[3].trim());
        LocalDate expirationDate = LocalDate.parse(parts[4].trim());
        int temperature = Integer.parseInt(parts[5].trim());
        return new MedicationBatch(name, price, count, batchCount, expirationDate, temperature);
    }

    @Override
    public String toString() {
        return medicationName + " | Price: " + price + " | Count: " + count
                + " | BatchCount: " + batchCount + " | Exp: " + expirationDate
                + " | Temp: " + temperature + " C";
    }
}
