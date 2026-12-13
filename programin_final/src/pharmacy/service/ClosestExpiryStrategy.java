package pharmacy.service;

import pharmacy.model.MedicationBatch;
import java.util.ArrayList;

// Sorts batches so the closest expiration date comes first using Quick Sort
public class ClosestExpiryStrategy implements BatchSelectionStrategy {
    @Override
    public ArrayList<MedicationBatch> sortBatches(ArrayList<MedicationBatch> batches) {
        ArrayList<MedicationBatch> sorted = new ArrayList<>(batches);
        if (sorted.size() > 1) {
            quickSort(sorted, 0, sorted.size() - 1);
        }
        return sorted;
    }

    private void quickSort(ArrayList<MedicationBatch> list, int low, int high) {
        if (low < high) {
            int pivotIndex = partition(list, low, high);
            quickSort(list, low, pivotIndex - 1);
            quickSort(list, pivotIndex + 1, high);
        }
    }

    private int partition(ArrayList<MedicationBatch> list, int low, int high) {
        MedicationBatch pivot = list.get(high);
        int i = low - 1;

        for (int j = low; j < high; j++) {
            // Earlier expiration date goes before the pivot
            if (!list.get(j).getExpirationDate().isAfter(pivot.getExpirationDate())) {
                i++;
                swap(list, i, j);
            }
        }
        swap(list, i + 1, high);
        return i + 1;
    }

    private void swap(ArrayList<MedicationBatch> list, int i, int j) {
        MedicationBatch temp = list.get(i);
        list.set(i, list.get(j));
        list.set(j, temp);
    }
}
