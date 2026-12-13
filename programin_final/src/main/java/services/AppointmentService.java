package services;



import appointments.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import patients.Patient;
import storage.AppointmentRepository;
import users.Doctor;

public class AppointmentService {
    private AppointmentRepository appointmentRepository;
    private PatientService patientService;
    private UserService userService;
    private int appointmentCounter;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              PatientService patientService,
                              UserService userService) {
        this.appointmentRepository = appointmentRepository;
        this.patientService = patientService;
        this.userService = userService;
        this.appointmentCounter = 1 + appointmentRepository.findAll().size();
    }

    public Appointment bookAppointment(String patientId, String doctorId, LocalDateTime dateTime) {
        Patient patient = patientService.findPatientById(patientId);
        Doctor doctor = userService.findDoctorById(doctorId);

        if (!doctor.isActive()) {
            throw new IllegalStateException("Cannot book with an inactive doctor.");
        }

        int duration = doctor.getAppointmentDurationMinutes();
        validateSlot(doctor, dateTime, duration, null);

        String id = String.format("APT-%04d", appointmentCounter++);
        Appointment appointment = new Appointment(
                id, patient.getPatientId(), doctor.getId(), doctor.getDepartment(), dateTime, duration
        );
        appointmentRepository.save(appointment);
        return appointment;
    }

    public Appointment bookAppointmentByDepartment(String patientId, String department, LocalDateTime dateTime) {
        List<Doctor> deptDoctors = userService.getActiveDoctorsByDepartment(department);
        for (int i = 0; i < deptDoctors.size(); i++) {
            Doctor doc = deptDoctors.get(i);
            try {
                return bookAppointment(patientId, doc.getId(), dateTime);
            } catch (RuntimeException ex) {
            }
        }
        throw new IllegalStateException("No available doctor in department " + department + " at " + dateTime);
    }

    public void rescheduleAppointment(String appointmentId, LocalDateTime newDateTime) {
        Appointment appointment = findAppointmentById(appointmentId);
        Doctor doctor = userService.findDoctorById(appointment.getDoctorId());

        validateSlot(doctor, newDateTime, appointment.getDurationMinutes(), appointmentId);
        appointment.reschedule(newDateTime);
        appointmentRepository.update(appointment);
    }

    public void checkInAppointment(String appointmentId) {
        Appointment appointment = findAppointmentById(appointmentId);
        appointment.checkIn();
        appointmentRepository.update(appointment);
    }

    public void startConsultation(String appointmentId) {
        Appointment appointment = findAppointmentById(appointmentId);
        appointment.startConsultation();
        appointmentRepository.update(appointment);
    }

    public void completeAppointment(String appointmentId) {
        Appointment appointment = findAppointmentById(appointmentId);
        appointment.complete();
        appointmentRepository.update(appointment);
    }

    public void cancelAppointment(String appointmentId) {
        Appointment appointment = findAppointmentById(appointmentId);
        appointment.cancel();
        appointmentRepository.update(appointment);
    }

    public void markNoShow(String appointmentId) {
        Appointment appointment = findAppointmentById(appointmentId);
        appointment.markNoShow();
        appointmentRepository.update(appointment);
    }

    public List<LocalDateTime> getAvailableSlots(String doctorId, LocalDate date) {
        Doctor doctor = userService.findDoctorById(doctorId);
        List<LocalDateTime> available = new ArrayList<>();
        if (!doctor.isActive()) {
            return available;
        }

        int step = doctor.getAppointmentDurationMinutes();
        LocalTime cursor = doctor.getWorkStart();
        LocalTime workEnd = doctor.getWorkEnd();

        while (!cursor.plusMinutes(step).isAfter(workEnd)) {
            LocalDateTime slotStart = LocalDateTime.of(date, cursor);
            LocalDateTime slotEnd = slotStart.plusMinutes(step);
            if (isSlotFree(doctorId, slotStart, slotEnd, null)) {
                available.add(slotStart);
            }
            cursor = cursor.plusMinutes(step);
        }
        return available;
    }

    public List<Appointment> getDailySchedule(String doctorId, LocalDate date) {
        List<Appointment> all = appointmentRepository.findAll();
        List<Appointment> daily = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            Appointment apt = all.get(i);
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
        List<Appointment> all = appointmentRepository.findAll();
        List<Appointment> weekly = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            Appointment apt = all.get(i);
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
        List<Appointment> all = appointmentRepository.findAll();
        List<Appointment> result = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getDoctorId().equals(doctorId)) {
                result.add(all.get(i));
            }
        }
        return result;
    }

    public Appointment findAppointmentById(String appointmentId) {
        List<Appointment> all = appointmentRepository.findAll();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getAppointmentId().equalsIgnoreCase(appointmentId)) {
                return all.get(i);
            }
        }
        throw new IllegalArgumentException("Appointment not found: " + appointmentId);
    }

    private void validateSlot(Doctor doctor, LocalDateTime start, int durationMinutes, String ignoreAptId) {
        LocalTime startTime = start.toLocalTime();
        LocalTime endTime = start.plusMinutes(durationMinutes).toLocalTime();

        if (startTime.isBefore(doctor.getWorkStart()) || endTime.isAfter(doctor.getWorkEnd())) {
            throw new IllegalArgumentException("Requested time is outside the doctor's working hours.");
        }

        if (!isSlotFree(doctor.getId(), start, start.plusMinutes(durationMinutes), ignoreAptId)) {
            throw new IllegalStateException("Doctor already has an appointment during this time slot.");
        }
    }

    private boolean isSlotFree(String doctorId, LocalDateTime start, LocalDateTime end, String ignoreAptId) {
        List<Appointment> all = appointmentRepository.findAll();
        for (int i = 0; i < all.size(); i++) {
            Appointment existing = all.get(i);
            if (ignoreAptId != null && existing.getAppointmentId().equals(ignoreAptId)) {
                continue;
            }
            if (existing.getDoctorId().equals(doctorId)
                    && !"CANCELLED".equals(existing.getStatus())
                    && !"NO_SHOW".equals(existing.getStatus())) {
                LocalDateTime existingStart = existing.getDateTime();
                LocalDateTime existingEnd = existing.getEndTime();
                if (start.isBefore(existingEnd) && end.isAfter(existingStart)) {
                    return false;
                }
            }
        }
        return true;
    }
}