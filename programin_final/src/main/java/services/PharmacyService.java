package services;


import java.util.ArrayList;
import java.util.List;
import pharmacy.MedicationBatch;
import pharmacy.Pharmacy;
import pharmacy.Prescription;
import pharmacy.PrescriptionItem;

public class PharmacyService {
    private Pharmacy pharmacy;
    private List<Prescription> prescriptions;

    public PharmacyService(Pharmacy pharmacy) {
        this.pharmacy = pharmacy;
        this.prescriptions = new ArrayList<>();
    }

    public void addBatch(MedicationBatch batch) {
        pharmacy.addBatch(batch);
    }

    public void submitPrescription(Prescription prescription) {
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription cannot be null.");
        }
        prescriptions.add(prescription);
    }

    public List<Prescription> getPendingPrescriptions() {
        List<Prescription> pending = new ArrayList<>();
        for (int i = 0; i < prescriptions.size(); i++) {
            if ("PENDING".equalsIgnoreCase(prescriptions.get(i).getStatus())) {
                pending.add(prescriptions.get(i));
            }
        }
        return pending;
    }

    public double dispensePrescription(String prescriptionId, boolean allowPartial) {
        Prescription rx = findPrescriptionById(prescriptionId);
        if (!"PENDING".equalsIgnoreCase(rx.getStatus())) {
            throw new IllegalStateException("Prescription has already been processed.");
        }

        List<PrescriptionItem> items = rx.getItems();
        if (!allowPartial) {
            for (int i = 0; i < items.size(); i++) {
                PrescriptionItem item = items.get(i);
                int available = pharmacy.getAvailableQuantity(item.getMedicineName());
                if (available < item.getQuantity()) {
                    throw new IllegalStateException("Insufficient stock for: " + item.getMedicineName());
                }
            }
        }

        double totalDispensedCost = 0.0;
        boolean anyDispensed = false;
        boolean allFulfilled = true;

        for (int i = 0; i < items.size(); i++) {
            PrescriptionItem item = items.get(i);
            int available = pharmacy.getAvailableQuantity(item.getMedicineName());
            if (available <= 0) {
                allFulfilled = false;
                continue;
            }

            int qtyToDispense = Math.min(item.getQuantity(), available);
            if (qtyToDispense < item.getQuantity()) {
                allFulfilled = false;
            }

            double itemCost = pharmacy.dispense(item.getMedicineName(), qtyToDispense);
            totalDispensedCost += itemCost;
            anyDispensed = true;
        }

        if (!anyDispensed) {
            rx.setStatus("REJECTED");
            throw new IllegalStateException("None of the prescribed medications are available in stock.");
        }

        rx.setStatus(allFulfilled ? "DISPENSED" : "PARTIALLY_DISPENSED");
        return totalDispensedCost;
    }

    public List<MedicationBatch> getAllBatches() {
        return pharmacy.getAllBatches();
    }

    public Prescription findPrescriptionById(String prescriptionId) {
        for (int i = 0; i < prescriptions.size(); i++) {
            if (prescriptions.get(i).getPrescriptionId().equalsIgnoreCase(prescriptionId)) {
                return prescriptions.get(i);
            }
        }
        throw new IllegalArgumentException("Prescription not found: " + prescriptionId);
    }
}