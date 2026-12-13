
package hospital.patients;

import hospital.storage.HistoryFile;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

public final class Patient {

    private final UUID id;
    private PatientDetails details;
    private final HistoryFile history;

    // Register a new patient
    public Patient(Path directory, PatientDetails details)
            throws IOException {

        this.id = UUID.randomUUID();
        this.details = java.util.Objects.requireNonNull(details);
        this.history = new HistoryFile(directory, id);

        history.create(details);
    }

    // Load an existing patient
    private Patient(Path directory, UUID id)
            throws IOException {

        this.id = id;
        this.history = new HistoryFile(directory, id);
        this.details = history.load();
    }

    public static Patient load(Path directory, UUID id)
            throws IOException {

        return new Patient(directory, id);
    }

    public void updateDetails(PatientDetails updated) throws IOException {
        history.updatePatientDetails(updated);
        this.details = updated;
    }

    // Add a new visit to the file
    public void addVisit(Visit visit) throws IOException {
        history.append(visit);
    }

    // Retrieve a visit relative to the latest visit
    public Visit getVisit(int offset) throws IOException {
        return history.getVisit(offset);
    }

    // Retrieve the latest visit
    public Visit getLatestVisit() throws IOException {
        return history.getVisit(0);
    }

    // Retrieve the visit before the latest one
    public Visit getPreviousVisit() throws IOException {
        return history.getVisit(1);
    }

    // Get the number of completed visits
    public int getVisitCount() throws IOException {
        return history.getVisitCount();
    }

    public UUID getId() {
        return id;
    }

    public PatientDetails getDetails() {
        return details;
    }

    public String getPrescription() throws IOException {

        Visit latest = getLatestVisit();

        return latest == null ? "" : latest.prescription();
    }

    public String getMedicalHistory() throws IOException {
        return history.read();
    }
}
