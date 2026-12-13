package reception;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import model.Doctor;
import model.Patient;
import service.DepartmentDoctorService;
import service.PatientService;

public class ReceptionService {
    private PatientService patientService;
    private DepartmentDoctorService doctorService;
    private QueueManager queueManager;
    private List<Appointment> appointments;
    private int appointmentCounter;

    public ReceptionService(PatientService patientService,
                            DepartmentDoctorService doctorService,
                            QueueManager queueManager) {
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.queueManager = queueManager;
        this.appointments = new ArrayList<>();
        this.appointmentCounter = 1;
    }

    public Patient registerPatient(String name, String phone, String address,
                                   String dateOfBirth, String emergencyContact) {
        return patientService.registerPatient(name, phone, address, dateOfBirth, emergencyContact);
    }

    public void updatePatientDetails(String patientId, String phone,
                                     String address, String emergencyContact) {
        patientService.updatePatient(patientId, phone, address, emergencyContact);
    }

    public Appointment bookAppointment(String patientId, String doctorId, LocalDateTime dateTime) {
        Patient patient = patientService.findById(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found: " + patientId);
        }

        Doctor doctor = doctorService.findDoctorById(doctorId);
        if (doctor == null || !doctor.isActive()) {
            throw new IllegalArgumentException("Doctor is unavailable or inactive.");
        }

        int duration = doctor.getAppointmentDuration();
        validateSlot(doctor, dateTime, duration, null);

        String id = String.format("APT-%04d", appointmentCounter++);
        Appointment appointment = new Appointment(
                id, patientId, doctorId, doctor.getDepartmentId(), dateTime, duration
        );
        appointments.add(appointment);
        return appointment;
    }

    public Appointment bookAppointmentByDepartment(String patientId, String departmentId, LocalDateTime dateTime) {
        List<Doctor> deptDoctors = doctorService.getDoctorsByDepartment(departmentId);
        for (int i = 0; i < deptDoctors.size(); i++) {
            Doctor doc = deptDoctors.get(i);
            if (!doc.isActive()) {
                continue;
            }
            try {
                return bookAppointment(patientId, doc.getUserId(), dateTime);
            } catch (RuntimeException ex) {
            }
        }
        throw new IllegalStateException("No available doctor in department " + departmentId + " at " + dateTime);
    }

    public void rescheduleAppointment(String appointmentId, LocalDateTime newDateTime) {
        Appointment appointment = findAppointmentById(appointmentId);
        Doctor doctor = doctorService.findDoctorById(appointment.getDoctorId());

        validateSlot(doctor, newDateTime, appointment.getDurationMinutes(), appointmentId);
        appointment.reschedule(newDateTime);
    }

    public void checkInPatient(String appointmentId) {
        Appointment appointment = findAppointmentById(appointmentId);
        appointment.checkIn();
        queueManager.enqueuePatient(appointment);
    }

    public void startConsultation(String appointmentId) {
        Appointment appointment = findAppointmentById(appointmentId);
        appointment.startConsultation();
    }

    public void completeConsultation(String appointmentId) {
        Appointment appointment = findAppointmentById(appointmentId);
        appointment.complete();
    }

    public void cancelAppointment(String appointmentId) {
        Appointment appointment = findAppointmentById(appointmentId);
        appointment.cancel();
    }

    public void markNoShow(String appointmentId) {
        Appointment appointment = findAppointmentById(appointmentId);
        appointment.markNoShow();
    }

    public List<Appointment> getDoctorQueue(String doctorId) {
        return queueManager.getWaitingQueue(doctorId);
    }

    public List<LocalDateTime> getAvailableSlots(String doctorId, LocalDate date) {
        Doctor doctor = doctorService.findDoctorById(doctorId);
        List<LocalDateTime> availableSlots = new ArrayList<>();
        if (doctor == null || !doctor.isActive()) {
            return availableSlots;
        }

        int step = doctor.getAppointmentDuration();
        LocalTime cursor = doctor.getWorkSchedule().getStartTime(date.getDayOfWeek());
        LocalTime workEnd = doctor.getWorkSchedule().getEndTime(date.getDayOfWeek());

        if (cursor == null || workEnd == null) {
            return availableSlots;
        }

        while (!cursor.plusMinutes(step).isAfter(workEnd)) {
            LocalDateTime slotStart = LocalDateTime.of(date, cursor);
            LocalDateTime slotEnd = slotStart.plusMinutes(step);
            if (isSlotFree(doctorId, slotStart, slotEnd, null)) {
                availableSlots.add(slotStart);
            }
            cursor = cursor.plusMinutes(step);
        }
        return availableSlots;
    }

    public List<Appointment> getDailySchedule(String doctorId, LocalDate date) {
        List<Appointment> daily = new ArrayList<>();
        for (int i = 0; i < appointments.size(); i++) {
            Appointment apt = appointments.get(i);
            if (apt.getDoctorId().equals(doctorId)
                    && apt.getDateTime().toLocalDate().equals(date)
                    && !"CANCELLED".equals(apt.getStatus())) {
                daily.add(apt);
            }
        }
        return daily;
    }

    public List<Appointment> getWeeklySchedule(String doctorId, LocalDate weekStart) {
        LocalDate weekEnd = weekStart.plusDays(6);
        List<Appointment> weekly = new ArrayList<>();
        for (int i = 0; i < appointments.size(); i++) {
            Appointment apt = appointments.get(i);
            LocalDate aptDate = apt.getDateTime().toLocalDate();
            if (apt.getDoctorId().equals(doctorId)
                    && !aptDate.isBefore(weekStart)
                    && !aptDate.isAfter(weekEnd)
                    && !"CANCELLED".equals(apt.getStatus())) {
                weekly.add(apt);
            }
        }
        return weekly;
    }

    public List<Appointment> getAppointmentsForDoctor(String doctorId) {
        List<Appointment> result = new ArrayList<>();
        for (int i = 0; i < appointments.size(); i++) {
            Appointment apt = appointments.get(i);
            if (apt.getDoctorId().equals(doctorId)) {
                result.add(apt);
            }
        }
        return result;
    }

    private void validateSlot(Doctor doctor, LocalDateTime start, int durationMinutes, String ignoreAppointmentId) {
        LocalDateTime end = start.plusMinutes(durationMinutes);

        if (!doctor.getWorkSchedule().isWithinWorkingHours(start, end)) {
            throw new IllegalArgumentException("Requested time is outside the doctor's working hours.");
        }

        if (!isSlotFree(doctor.getUserId(), start, end, ignoreAppointmentId)) {
            throw new IllegalStateException("Doctor already has an appointment during this time slot.");
        }
    }

    private boolean isSlotFree(String doctorId, LocalDateTime start, LocalDateTime end, String ignoreAppointmentId) {
        for (int i = 0; i < appointments.size(); i++) {
            Appointment existing = appointments.get(i);
            if (ignoreAppointmentId != null && existing.getAppointmentId().equals(ignoreAppointmentId)) {
                continue;
            }
            if (existing.getDoctorId().equals(doctorId)
                    && !"CANCELLED".equals(existing.getStatus())
                    && !"NO_SHOW".equals(existing.getStatus())) {
                LocalDateTime existingStart = existing.getDateTime();
                LocalDateTime existingEnd = existing.getEndTime();
                boolean overlaps = start.isBefore(existingEnd) && end.isAfter(existingStart);
                if (overlaps) {
                    return false;
                }
            }
        }
        return true;
    }

    public Appointment findAppointmentById(String appointmentId) {
        for (int i = 0; i < appointments.size(); i++) {
            if (appointments.get(i).getAppointmentId().equals(appointmentId)) {
                return appointments.get(i);
            }
        }
        throw new IllegalArgumentException("Appointment not found: " + appointmentId);
    }
}