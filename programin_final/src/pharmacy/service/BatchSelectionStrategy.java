package pharmacy.service;

import pharmacy.model.MedicationBatch;
import java.util.ArrayList;

// Strategy interface for choosing which batch to take medicine from first (OCP & LSP)
public interface BatchSelectionStrategy {
    ArrayList<MedicationBatch> sortBatches(ArrayList<MedicationBatch> batches);
}
