package services;


import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;
import java.io.IOException;
import java.util.List;
import pharmacy.model.MedicationBatch;
import pharmacy.service.Pharmacy;
import services.contracts.Prescription;
import services.contracts.PrescriptionItem;

public class PharmacyService {
    private Pharmacy pharmacy;
    private java.util.Set<String> catalog = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    public void useCatalog(java.util.Set<String> names) { catalog = names; }
    public java.util.Set<String> catalog() { return java.util.Set.copyOf(catalog); }
    private List<Prescription> prescriptions;

    public PharmacyService(Pharmacy pharmacy) {
        this.pharmacy = pharmacy;
        this.prescriptions = new ArrayList<>();
    }

    public record Fill(String id, String orderId, java.time.LocalDateTime time,
                       Map<String,Integer> quantities, double cost) implements java.io.Serializable {}
    private List<Fill> fills = new ArrayList<>();

    public PharmacyService(Pharmacy stock, List<Prescription> orders, List<Fill> events) {
        this(stock);
        prescriptions = orders;
        fills = events;
    }

    public List<Fill> fills() { return List.copyOf(fills); }
    public List<Prescription> orders() { return List.copyOf(prescriptions); }

    private boolean open(Prescription order) {
        return "PENDING".equalsIgnoreCase(order.getStatus()) ||
                "PARTIALLY_DISPENSED".equalsIgnoreCase(order.getStatus());
    }

    // Allocate previous fills to repeated lines in original prescribing order.
    public synchronized List<Integer> remaining(Prescription order) {
        Map<String,Integer> supplied = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Fill fill : fills) if (fill.orderId().equals(order.getPrescriptionId()))
            fill.quantities().forEach((key, units) -> supplied.merge(key, units, Math::addExact));
        List<Integer> result = new ArrayList<>();
        for (PrescriptionItem line : order.getItems()) {
            String key = line.getMedicineName().trim();
            int units = supplied.getOrDefault(key, 0);
            result.add(Math.max(0, line.getQuantity() - units));
            supplied.put(key, Math.max(0, units - line.getQuantity()));
        }
        return result;
    }

    public boolean addBatch(MedicationBatch batch) throws IOException {
        boolean saved = pharmacy.addBatch(batch.getMedicationName(), batch.getPrice(),
                batch.getCount(), batch.getExpirationDate(), batch.getTemperature());
        if (saved) catalog.add(batch.getMedicationName().strip());
        return saved;
    }

    public synchronized void submitPrescription(Prescription prescription) {
        validatePrescription(prescription);
        prescriptions.add(prescription);
    }

    synchronized void validatePrescription(Prescription prescription) {
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription cannot be null.");
        }
        String id = prescription.getPrescriptionId();
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Prescription ID required.");
        for (Prescription existing : prescriptions)
            if (existing.getPrescriptionId().equalsIgnoreCase(id))
                throw new IllegalArgumentException("Duplicate prescription ID.");
        if (prescription.getItems() == null || prescription.getItems().isEmpty())
            throw new IllegalArgumentException("Empty prescription");
        Map<String,Integer> requested = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (PrescriptionItem item : prescription.getItems()) {
            if (item == null || item.getMedicineName() == null || item.getMedicineName().isBlank()
                    || item.getQuantity() < 1) throw new IllegalArgumentException("Invalid prescription item.");
            requested.merge(item.getMedicineName().strip(), item.getQuantity(), Math::addExact);
        }
    }

    public synchronized List<Prescription> getPendingPrescriptions() {
        List<Prescription> pending = new ArrayList<>();
        for (int i = 0; i < prescriptions.size(); i++) {
            if (open(prescriptions.get(i))) {
                pending.add(prescriptions.get(i));
            }
        }
        return pending;
    }

    public synchronized double dispensePrescription(String prescriptionId, boolean allowPartial) throws IOException {
        synchronized (pharmacy) {
            Prescription rx = findPrescriptionById(prescriptionId);
            if (!open(rx))
                throw new IllegalStateException("Prescription has already been processed.");

            // Check the total for each medicine before touching any batch.
            Map<String, Integer> totals = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            if (rx.getItems() == null || rx.getItems().isEmpty())
                throw new IllegalArgumentException("A prescription needs items.");
            List<Integer> outstanding = remaining(rx);
            int index = 0;
            for (PrescriptionItem item : rx.getItems()) {
                int needed = outstanding.get(index++);
                if (needed == 0) continue;
                if (item == null || item.getMedicineName() == null ||
                        item.getMedicineName().isBlank() || item.getQuantity() <= 0)
                    throw new IllegalArgumentException("Invalid prescription item.");
                String name = item.getMedicineName().trim();
                int previous = totals.getOrDefault(name, 0);
                if (needed > Integer.MAX_VALUE - previous)
                    throw new IllegalArgumentException("Quantity overflow.");
                totals.put(name, previous + needed);
            }
            boolean complete = true;
            for (var entry : totals.entrySet()) {
                int available = pharmacy.checkAvailability(entry.getKey());
                if (available < entry.getValue()) {
                    if (!allowPartial)
                        throw new IllegalStateException("Insufficient stock for: " + entry.getKey());
                    complete = false;
                    entry.setValue(available);
                }
            }
            if (totals.values().stream().noneMatch(q -> q > 0)) {
                throw new IllegalStateException("None of the prescribed medications are available in stock.");
            }

            totals.values().removeIf(quantity -> quantity == 0);
            double cost = pharmacy.removeUnits(totals);
            fills.add(new Fill(java.util.UUID.randomUUID().toString(), rx.getPrescriptionId(),
                    java.time.LocalDateTime.now(), Map.copyOf(totals), cost));
            rx.setStatus(complete ? "DISPENSED" : "PARTIALLY_DISPENSED");
            return cost;
        }
    }

    public List<MedicationBatch> getAllBatches() {
        return pharmacy.getAllBatches();
    }

    public synchronized Prescription findPrescriptionById(String prescriptionId) {
        for (int i = 0; i < prescriptions.size(); i++) {
            if (prescriptions.get(i).getPrescriptionId().equalsIgnoreCase(prescriptionId)) {
                return prescriptions.get(i);
            }
        }
        throw new IllegalArgumentException("Prescription not found: " + prescriptionId);
    }
}