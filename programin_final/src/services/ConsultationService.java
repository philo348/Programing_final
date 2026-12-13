
package services;



import appointments.*;
import java.io.IOException;
import hospital.users.Doctor;
import java.util.function.Consumer;
import java.util.List;
import hospital.patients.Patient;
import hospital.patients.Visit;
import services.contracts.Prescription;

public class ConsultationService {
    private PatientService patientService;
    private AppointmentService appointmentService;
    private PharmacyService pharmacyService;
    private Repository<Patient> patientRepository;
    private Consumer<String> log;

    public ConsultationService(PatientService patientService,AppointmentService appointmentService,PharmacyService pharmacyService,Repository<Patient> patientRepository,Consumer<String> log) {
        this.patientService = patientService;
        this.appointmentService = appointmentService;
        this.pharmacyService = pharmacyService;
        this.patientRepository = patientRepository;
        this.log = log;
    }

    public String getPatientMedicalHistory(String patientId) throws IOException {
        Patient patient = patientService.findPatientById(patientId);
        return patient.getMedicalHistory();
    }

    public Visit completeConsultation(String appointmentId, String vitalsSummary,
                                      String symptoms, String diagnosis, String clinicalNotes,
                                      List<String> requestedTests, Prescription prescription) throws IOException {
        Appointment apt = appointmentService.findAppointmentById(appointmentId);
        if (!"IN_PROGRESS".equals(apt.getStatus())) {
            throw new IllegalStateException("Consultation can only be completed when appointment is IN_PROGRESS.");
        }
        if (diagnosis == null || diagnosis.trim().isEmpty()) {
            throw new IllegalArgumentException("Diagnosis is required before completing a consultation.");
        }

        if (prescription instanceof pharmacy.model.MedicationOrder order &&
                (!order.appointmentId.equals(apt.getAppointmentId()) || !order.patientId.equals(apt.getPatientId())
                        || !order.doctorId.equals(apt.getDoctorId())))
            throw new IllegalArgumentException("Prescription belongs to a different consultation.");
        if (prescription != null) {
            if (pharmacyService == null) throw new IllegalStateException("Pharmacy is unavailable.");
            pharmacyService.validatePrescription(prescription);
        }
        Patient patient = patientService.findPatientById(apt.getPatientId());
        Doctor doctor = appointmentService.doctorFor(apt);
        Visit visit = new Visit(
                apt.getDateTime().toLocalDate(), doctor.getId(), doctor.getName(),
                symptoms, vitalsSummary, diagnosis.trim(), clinicalNotes,
                requestedTests == null || requestedTests.isEmpty()
                        ? "" : "Requested only: " + String.join(", ", requestedTests),
                prescription == null ? "" : prescription.asText()
        );

        patient.addVisit(visit);
        patientRepository.update(patient);

        if (prescription != null && pharmacyService != null) {
            pharmacyService.submitPrescription(prescription);
        }

        appointmentService.completeAppointment(appointmentId);

        if (log != null) {
            log.accept("Completed consultation " + appointmentId + " for patient " + patient.getId());
        }
        return visit;
    }
}