
package services;



import appointments.*;
import java.time.LocalDateTime;
import java.util.List;
import patients.Patient;
import patients.Visit;
import pharmacy.Prescription;
import storage.HistoryFile;
import storage.PatientRepository;

public class ConsultationService {
    private PatientService patientService;
    private AppointmentService appointmentService;
    private PharmacyService pharmacyService;
    private PatientRepository patientRepository;
    private HistoryFile historyFile;

    public ConsultationService(PatientService patientService,AppointmentService appointmentService,PharmacyService pharmacyService,PatientRepository patientRepository,HistoryFile historyFile) {
        this.patientService = patientService;
        this.appointmentService = appointmentService;
        this.pharmacyService = pharmacyService;
        this.patientRepository = patientRepository;
        this.historyFile = historyFile;
    }

    public List<Visit> getPatientMedicalHistory(String patientId) {
        Patient patient = patientService.findPatientById(patientId);
        return patient.getMedicalHistory();
    }

    public Visit completeConsultation(String appointmentId, String vitalsSummary,
                                      String symptoms, String diagnosis, String clinicalNotes,
                                      List<String> requestedTests, Prescription prescription) {
        Appointment apt = appointmentService.findAppointmentById(appointmentId);
        if (!"IN_PROGRESS".equals(apt.getStatus())) {
            throw new IllegalStateException("Consultation can only be completed when appointment is IN_PROGRESS.");
        }
        if (diagnosis == null || diagnosis.trim().isEmpty()) {
            throw new IllegalArgumentException("Diagnosis is required before completing a consultation.");
        }

        Patient patient = patientService.findPatientById(apt.getPatientId());
        Visit visit = new Visit(
                "VIS-" + System.currentTimeMillis(),
                apt.getAppointmentId(),
                apt.getDoctorId(),
                LocalDateTime.now(),
                vitalsSummary,
                symptoms,
                diagnosis.trim(),
                clinicalNotes,
                requestedTests,
                prescription
        );

        patient.addVisit(visit);
        patientRepository.update(patient);

        if (prescription != null && pharmacyService != null) {
            pharmacyService.submitPrescription(prescription);
        }

        appointmentService.completeAppointment(appointmentId);

        if (historyFile != null) {
            historyFile.appendLog("Completed consultation " + appointmentId + " for patient " + patient.getPatientId());
        }
        return visit;
    }
}