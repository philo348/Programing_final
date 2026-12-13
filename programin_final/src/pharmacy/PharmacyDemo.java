package pharmacy;

import pharmacy.model.MedicationBatch;
import pharmacy.service.Pharmacy;
import pharmacy.storage.CsvPharmacyStorage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;

public class PharmacyDemo {
    public static void main(String[] args) throws IOException {
        String filePath = "pharmacy_inventory.csv";
        Pharmacy pharmacy = new Pharmacy(filePath);

        // Add valid batches
        pharmacy.addBatch("Paracetamol", 8.50, 40, LocalDate.now().plusMonths(3), 25);
        pharmacy.addBatch("Paracetamol", 8.50, 50, LocalDate.now().plusYears(1), 25);

        // Invalid: duplicate expiration date
        pharmacy.addBatch("Paracetamol", 8.50, 5, LocalDate.now().plusMonths(3), 25);

        // Invalid: exceeds max count of 100
        pharmacy.addBatch("Paracetamol", 8.50, 20, LocalDate.now().plusMonths(6), 25);

        // Check availability
        System.out.println("Available Paracetamol: " + pharmacy.checkAvailability("Paracetamol"));

        // Update price across all batches of Paracetamol
        pharmacy.updatePrice("Paracetamol", 10.00);

        // Remove 45 units (takes 40 from earliest expiring batch, then 5 from the next)
        pharmacy.removeUnit("Paracetamol", 45);

        // Simulate an expired batch inside the CSV file
        CsvPharmacyStorage storage = new CsvPharmacyStorage(filePath);
        ArrayList<MedicationBatch> list = storage.load();
        list.add(new MedicationBatch("Amoxicillin", 20.0, 10, 1, LocalDate.now().minusDays(2), 20));
        storage.save(list);

        pharmacy.loadFromFile();
        pharmacy.removeExpiredMedicine();

        System.out.println("\nRemaining batches:");
        for (MedicationBatch b : pharmacy.getAllBatches()) {
            System.out.println(b);
        }
    }
}
