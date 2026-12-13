package pharmacy.storage;

import pharmacy.model.MedicationBatch;
import java.io.IOException;
import java.util.ArrayList;

// Interface for saving and loading pharmacy data (DIP & ISP)
public interface PharmacyStorage {
    ArrayList<MedicationBatch> load() throws IOException;
    void save(ArrayList<MedicationBatch> batches) throws IOException;
}
