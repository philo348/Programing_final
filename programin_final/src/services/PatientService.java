
package services;



import java.time.LocalDate;
import java.nio.file.Path;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import hospital.patients.Patient;
import hospital.patients.PatientDetails;

public class PatientService {
    private Repository<Patient> patientRepository;
    private final Path directory;

    public PatientService(Repository<Patient> patientRepository, Path directory) {
        this.patientRepository = patientRepository;
        this.directory = directory;
    }

    public Patient registerPatient(String name, String phone, String address,LocalDate dateOfBirth, String emergencyContact) throws IOException {
        validatePatientInput(name, phone, dateOfBirth, emergencyContact);

        PatientDetails details = new PatientDetails(name.trim(), phone.trim(), address, dateOfBirth, emergencyContact);
        Patient patient = new Patient(directory, details);
        patientRepository.save(patient);
        return patient;
    }

    public void updatePatient(String patientId, String name, String phone,String address, LocalDate dateOfBirth, String emergencyContact) throws IOException {
        validatePatientInput(name, phone, dateOfBirth, emergencyContact);
        Patient patient = findPatientById(patientId);
       
        patient.updateDetails(new PatientDetails(name.trim(), phone.trim(), address, dateOfBirth, emergencyContact));
        patientRepository.update(patient);
    }

    public Patient findPatientById(String patientId) {
        List<Patient> all = patientRepository.findAll();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getId().toString().equalsIgnoreCase(patientId)) {
                return all.get(i);
            }
        }
        throw new IllegalArgumentException("Patient not found: " + patientId);
    }

    // Multi-criteria search (ID, Name, or Phone)
    public List<Patient> searchPatients(String query) {
        List<Patient> all = patientRepository.findAll();
        if (query == null || query.trim().isEmpty()) {
            return all;
        }
        String q = query.trim().toLowerCase();
        List<Patient> matches = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            Patient p = all.get(i);
            PatientDetails d = p.getDetails();
            if (p.getId().toString().toLowerCase().contains(q)
                    || d.name().toLowerCase().contains(q)
                    || d.phone().contains(q)) {
                matches.add(p);
            }
        }
        return matches;
    }

    private void validatePatientInput(String name, String phone, LocalDate dob, String emergencyContact) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Patient name is required.");
        }
        if (phone == null || !phone.trim().matches("\\d{11}")) {
            throw new IllegalArgumentException("Phone number must be 11 digits.");
        }
        if (dob == null || dob.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Date of birth must be in the past.");
        }
        if (emergencyContact == null || emergencyContact.trim().isEmpty()) {
            throw new IllegalArgumentException("Emergency contact is required.");
        }
    }
}