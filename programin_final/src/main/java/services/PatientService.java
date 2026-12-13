
package services;



import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import patients.Patient;
import patients.PatientDetails;
import storage.PatientRepository;

public class PatientService {
    private PatientRepository patientRepository;
    private int idCounter;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
        this.idCounter = 1001 + patientRepository.findAll().size();
    }

    public Patient registerPatient(String name, String phone, String address,LocalDate dateOfBirth, String emergencyContact) {validatePatientInput(name, phone, dateOfBirth, emergencyContact);

        // Prevent duplicate phone registration
        List<Patient> existing = patientRepository.findAll();
        for (int i = 0; i < existing.size(); i++) {
            if (existing.get(i).getDetails().getPhone().equals(phone.trim())) {
                throw new IllegalArgumentException("A patient with phone " + phone + " is already registered.");
            }
        }

        String patientId = "P-" + (idCounter++);
        PatientDetails details = new PatientDetails(name.trim(), phone.trim(), address, dateOfBirth, emergencyContact);
        Patient patient = new Patient(patientId, details);
        patientRepository.save(patient);
        return patient;
    }

    public void updatePatient(String patientId, String name, String phone,String address, LocalDate dateOfBirth, String emergencyContact) {validatePatientInput(name, phone, dateOfBirth, emergencyContact);
        Patient patient = findPatientById(patientId);
        PatientDetails details = patient.getDetails();
        details.setName(name.trim());
        details.setPhone(phone.trim());
        details.setAddress(address);
        details.setDateOfBirth(dateOfBirth);
        details.setEmergencyContact(emergencyContact);
        patientRepository.update(patient);
    }

    public Patient findPatientById(String patientId) {
        List<Patient> all = patientRepository.findAll();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getPatientId().equalsIgnoreCase(patientId)) {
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
            if (p.getPatientId().toLowerCase().contains(q)
                    || d.getName().toLowerCase().contains(q)
                    || d.getPhone().contains(q)) {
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