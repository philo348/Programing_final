package services.contracts;

import java.util.List;

// Shared prescription contract for consultations and the dispensary.
public interface Prescription {
    String getPrescriptionId();
    String getStatus();
    void setStatus(String status);
    List<? extends PrescriptionItem> getItems();
    String asText(); // Single-line snapshot for hospital.patients.Visit
}
