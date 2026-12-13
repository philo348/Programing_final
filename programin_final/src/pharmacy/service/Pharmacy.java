package pharmacy.service;

import pharmacy.model.MedicationBatch;
import pharmacy.storage.CsvPharmacyStorage;
import pharmacy.storage.PharmacyStorage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Map;

public class Pharmacy {
    public static final int MAX_COUNT_PER_MEDICINE = 100;

    private PharmacyStorage storage;
    private BatchSelectionStrategy strategy;
    private ArrayList<MedicationBatch> batches;

    public Pharmacy(String csvFilePath) throws IOException {
        this(new CsvPharmacyStorage(csvFilePath), new ClosestExpiryStrategy());
    }

    public Pharmacy(PharmacyStorage storage, BatchSelectionStrategy strategy) throws IOException {
        setStorage(storage);
        setStrategy(strategy);
        this.batches = new ArrayList<>();
        loadFromFile();
    }

    // ---- Getters & Setters ----

    public PharmacyStorage getStorage() {
        return storage;
    }

    public void setStorage(PharmacyStorage storage) {
        if (storage == null) {
            throw new IllegalArgumentException("Storage cannot be null.");
        }
        this.storage = storage;
    }

    public BatchSelectionStrategy getStrategy() {
        return strategy;
    }

    public void setStrategy(BatchSelectionStrategy strategy) {
        if (strategy == null) {
            throw new IllegalArgumentException("Strategy cannot be null.");
        }
        this.strategy = strategy;
    }

    public synchronized ArrayList<MedicationBatch> getAllBatches() {
        ArrayList<MedicationBatch> copy = new ArrayList<>();
        for (MedicationBatch b : batches)
            copy.add(new MedicationBatch(b.getMedicationName(), b.getPrice(), b.getCount(),
                    b.getBatchCount(), b.getExpirationDate(), b.getTemperature()));
        return copy;
    }

    // ---- File Handling ----

    public synchronized void loadFromFile() throws IOException {
        batches = storage.load();
    }

    public synchronized void saveToFile() throws IOException {
        storage.save(batches);
    }

    // ---- Core Methods ----

    public synchronized boolean addBatch(String medicationName, double price, int count,
                            LocalDate expirationDate, int temperature) throws IOException {
        if (medicationName == null || medicationName.trim().isEmpty()) {
            System.out.println("Error: Medication name cannot be empty.");
            return false;
        }
        if (!Double.isFinite(price) || price < 0 || count <= 0 || expirationDate == null) {
            System.out.println("Error: Invalid batch details.");
            return false;
        }

        removeExpiredMedicine();

        if (expirationDate.isBefore(LocalDate.now())) {
            System.out.println("Error: Cannot add expired batch of " + medicationName + ".");
            return false;
        }

        if (hasExpirationDate(medicationName, expirationDate)) {
            System.out.println("Error: " + medicationName + " already has a batch expiring on "
                    + expirationDate + ". Batch not added.");
            return false;
        }

        int currentTotal = getTotalCount(medicationName);
        if (count > MAX_COUNT_PER_MEDICINE - currentTotal) {
            System.out.println("Error: Adding " + count + " unit(s) of " + medicationName
                    + " exceeds maximum count of " + MAX_COUNT_PER_MEDICINE
                    + " (current: " + currentTotal + "). Batch not added.");
            return false;
        }

        MedicationBatch newBatch = new MedicationBatch(
                medicationName.trim(), price, count, 1, expirationDate, temperature);
        ArrayList<MedicationBatch> original = getAllBatches();
        batches.add(newBatch);
        updateBatchCounts(medicationName);
        saveOrRestore(original);
        return true;
    }

    public synchronized boolean removeUnit(String medicationName) throws IOException {
        return removeUnit(medicationName, 1);
    }

    public synchronized boolean removeUnit(String medicationName, int quantity) throws IOException {
        if (quantity <= 0) {
            System.out.println("Error: Quantity to remove must be positive.");
            return false;
        }

        removeExpiredMedicine();

        if (getTotalCount(medicationName) < quantity) return false;
        removeUnits(Map.of(medicationName, quantity));
        return true;
    }

    // Stage the existing removal operation across all lines, committing only once.
    public synchronized double removeUnits(Map<String, Integer> amounts) throws IOException {
        ArrayList<MedicationBatch> original = batches;
        batches = getAllBatches();
        try {
            double cost = 0;
            for (var entry : amounts.entrySet()) {
                String name = entry.getKey();
                int remaining = entry.getValue();
                if (remaining <= 0) throw new IllegalArgumentException("Positive quantity required.");
                for (MedicationBatch batch : strategy.sortBatches(getBatchesForMedicine(name))) {
                    if (remaining == 0) break;
                    if (batch.isExpired()) continue;
                    int taken = Math.min(remaining, batch.getCount());
                    cost += taken * batch.getPrice();
                    batch.setCount(batch.getCount() - taken);
                    remaining -= taken;
                    if (batch.getCount() == 0) batches.remove(batch);
                }
                if (remaining != 0) throw new IllegalStateException("Insufficient stock for " + name);
                updateBatchCounts(name);
            }
            if (!Double.isFinite(cost)) throw new IllegalArgumentException("Invalid total.");
            saveToFile();
            return cost;
        } catch (IOException | RuntimeException failure) {
            batches = original;
            throw failure;
        }
    }

    public synchronized void removeExpiredMedicine() throws IOException {
        ArrayList<MedicationBatch> original = getAllBatches();
        boolean changed = false;

        for (int i = batches.size() - 1; i >= 0; i--) {
            MedicationBatch batch = batches.get(i);
            if (batch.isExpired()) {
                System.out.println("Error: Medicine batch expired and removed -> " + batch);
                batches.remove(i);
                updateBatchCounts(batch.getMedicationName());
                changed = true;
            }
        }

        if (changed) {
            saveOrRestore(original);
        }
    }

    public synchronized int checkAvailability(String medicationName) throws IOException {
        removeExpiredMedicine();
        return getTotalCount(medicationName);
    }

    public synchronized boolean updatePrice(String medicationName, double newPrice) throws IOException {
        if (!Double.isFinite(newPrice) || newPrice < 0) {
            System.out.println("Error: Price cannot be negative.");
            return false;
        }

        ArrayList<MedicationBatch> medBatches = getBatchesForMedicine(medicationName);
        if (medBatches.isEmpty()) {
            System.out.println("Error: Medicine not found: " + medicationName);
            return false;
        }

        ArrayList<MedicationBatch> original = getAllBatches();
        for (int i = 0; i < medBatches.size(); i++) {
            medBatches.get(i).setPrice(newPrice);
        }

        saveOrRestore(original);
        return true;
    }

    private void saveOrRestore(ArrayList<MedicationBatch> original) throws IOException {
        try {
            saveToFile();
        } catch (IOException | RuntimeException failure) {
            batches = original;
            throw failure;
        }
    }

    // ---- Helper Methods ----

    private ArrayList<MedicationBatch> getBatchesForMedicine(String medicationName) {
        ArrayList<MedicationBatch> result = new ArrayList<>();
        for (int i = 0; i < batches.size(); i++) {
            MedicationBatch batch = batches.get(i);
            if (batch.getMedicationName().equalsIgnoreCase(medicationName.trim())) {
                result.add(batch);
            }
        }
        return result;
    }

    private boolean hasExpirationDate(String medicationName, LocalDate expirationDate) {
        ArrayList<MedicationBatch> medBatches = getBatchesForMedicine(medicationName);
        for (int i = 0; i < medBatches.size(); i++) {
            if (medBatches.get(i).getExpirationDate().equals(expirationDate)) {
                return true;
            }
        }
        return false;
    }

    private int getTotalCount(String medicationName) {
        int total = 0;
        ArrayList<MedicationBatch> medBatches = getBatchesForMedicine(medicationName);
        for (int i = 0; i < medBatches.size(); i++) {
            total += medBatches.get(i).getCount();
        }
        return total;
    }

    private void updateBatchCounts(String medicationName) {
        ArrayList<MedicationBatch> medBatches = getBatchesForMedicine(medicationName);
        int totalBatches = medBatches.size();
        for (int i = 0; i < medBatches.size(); i++) {
            medBatches.get(i).setBatchCount(totalBatches);
        }
    }
}
