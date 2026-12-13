package services;

import appointments.Appointment;
import java.io.IOException;
import hospital.schedules.TimeSlot;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import hospital.patients.Patient;

public class ReceptionService {
    private PatientService patientService;
    private AppointmentService appointmentService;
    private QueueService queueService;

    public ReceptionService(PatientService patientService,
                            AppointmentService appointmentService,
                            QueueService queueService) {
        this.patientService = patientService;
        this.appointmentService = appointmentService;
        this.queueService = queueService;
    }

    public Patient registerPatient(String name, String phone, String address,
                                   LocalDate dateOfBirth, String emergencyContact) throws IOException {
        return patientService.registerPatient(name, phone, address, dateOfBirth, emergencyContact);
    }

    public void updatePatientDetails(String patientId, String name, String phone,
                                     String address, LocalDate dateOfBirth, String emergencyContact) throws IOException {
        patientService.updatePatient(patientId, name, phone, address, dateOfBirth, emergencyContact);
    }

    public Appointment bookAppointment(String patientId, String doctorId, LocalDateTime dateTime) {
        return appointmentService.bookAppointment(patientId, doctorId, dateTime);
    }

    public Appointment bookAppointmentByDepartment(String patientId, String department, LocalDateTime dateTime) {
        return appointmentService.bookAppointmentByDepartment(patientId, department, dateTime);
    }

    public void rescheduleAppointment(String appointmentId, LocalDateTime newDateTime) {
        appointmentService.rescheduleAppointment(appointmentId, newDateTime);
    }

    public void cancelAppointment(String appointmentId) {
        appointmentService.cancelAppointment(appointmentId);
        queueService.removeCancelled(appointmentService.findAppointmentById(appointmentId));
    }

    public String checkInPatient(String appointmentId, boolean isUrgent) {
        appointmentService.checkInAppointment(appointmentId);
        Appointment appointment = appointmentService.findAppointmentById(appointmentId);
        return queueService.enqueuePatient(appointment, isUrgent);
    }

    public void handleNoResponse(String appointmentId, boolean markAsNoShow) {
        Appointment appointment = appointmentService.findAppointmentById(appointmentId);
        if (markAsNoShow) {
            appointmentService.markNoShow(appointmentId);
        }
        queueService.handleNoResponse(appointment, markAsNoShow);
    }

    public List<TimeSlot> getAvailableSlots(String doctorId, LocalDate date) {
        return appointmentService.getAvailableSlots(doctorId, date);
    }

    public List<Appointment> getDailySchedule(String doctorId, LocalDate date) {
        return appointmentService.getDailySchedule(doctorId, date);
    }

    public List<Appointment> getWeeklySchedule(String doctorId, LocalDate weekStart) {
        return appointmentService.getWeeklySchedule(doctorId, weekStart);
    }

    public List<Appointment> getDoctorQueue(String doctorId) {
        return queueService.getWaitingQueue(doctorId);
    }
}