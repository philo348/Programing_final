package services;

import appointments.Appointment;
import hospital.schedules.TimeSlot;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import hospital.patients.Patient;
import hospital.users.Doctor;

public class AppointmentService {
    private Repository<Appointment> appointmentRepository;
    private PatientService patientService;
    private UserService userService;
    private int appointmentCounter;

    public AppointmentService(Repository<Appointment> appointmentRepository,
                              PatientService patientService,
                              UserService userService) {
        this.appointmentRepository = appointmentRepository;
        this.patientService = patientService;
        this.userService = userService;
        this.appointmentCounter = 1 + appointmentRepository.findAll().size();
    }

    public Appointment bookAppointment(String patientId, String doctorId, LocalDateTime dateTime) {
        synchronized (appointmentRepository) {
            Patient patient = patientService.findPatientById(patientId);
            Doctor doctor = userService.findDoctorById(doctorId);

            if (!doctor.isActive()) {
                throw new IllegalStateException("Cannot book with an inactive or on-leave doctor.");
            }

            int duration = doctor.getAppointmentDuration();
            validateSlot(doctor, dateTime, duration, null);

            Set<String> ids = new HashSet<>();
            for (Appointment existing : appointmentRepository.findAll())
                ids.add(existing.getAppointmentId().toUpperCase(Locale.ROOT));
            String id;
            do {
                id = String.format(Locale.ROOT, "APT-%04d", appointmentCounter++);
            } while (ids.contains(id));
            Appointment appointment = new Appointment(
                    id, patient.getId().toString(), String.valueOf(doctor.getId()), doctor.getDepartment().getName(), dateTime, duration
            );
            appointmentRepository.save(appointment);
            return appointment;
        }
    }

    public Appointment bookAppointmentByDepartment(String patientId, String department, LocalDateTime dateTime) {
        synchronized (appointmentRepository) {
            patientService.findPatientById(patientId);
            if (dateTime == null) throw new IllegalArgumentException("Select a date and time.");
            for (Doctor doc : userService.getActiveDoctorsByDepartment(department)) {
                String doctorId = String.valueOf(doc.getId());
                TimeSlot slot = new TimeSlot(dateTime, dateTime.plusMinutes(doc.getAppointmentDuration()));
                if (doc.getTimeSlots(dateTime.toLocalDate()).contains(slot) && isSlotFree(doctorId, slot, null))
                    return bookAppointment(patientId, doctorId, dateTime);
            }
            throw new IllegalStateException("No available doctor in department " + department + " at " + dateTime);
        }
    }

    public void rescheduleAppointment(String appointmentId, LocalDateTime newDateTime) {
        synchronized (appointmentRepository) {
            Appointment appointment = findAppointmentById(appointmentId);
            Doctor doctor = userService.findDoctorById(appointment.getDoctorId());

            if (!doctor.isActive()) {
                throw new IllegalStateException("Cannot reschedule with an inactive doctor.");
            }

            validateSlot(doctor, newDateTime, appointment.getDurationMinutes(), appointmentId);
            appointment.reschedule(newDateTime);
            appointmentRepository.update(appointment);
        }
    }

    public void checkInAppointment(String appointmentId) {
        synchronized (appointmentRepository) {
            Appointment appointment = findAppointmentById(appointmentId);
            appointment.checkIn();
            appointmentRepository.update(appointment);
        }
    }

    public void startConsultation(String appointmentId) {
        synchronized (appointmentRepository) {
            Appointment appointment = findAppointmentById(appointmentId);
            appointment.startConsultation();
            appointmentRepository.update(appointment);
        }
    }

    public void completeAppointment(String appointmentId) {
        synchronized (appointmentRepository) {
            Appointment appointment = findAppointmentById(appointmentId);
            appointment.complete();
            appointmentRepository.update(appointment);
        }
    }

    public void cancelAppointment(String appointmentId) {
        synchronized (appointmentRepository) {
            Appointment appointment = findAppointmentById(appointmentId);
            appointment.cancel();
            appointmentRepository.update(appointment);
        }
    }

    public void markNoShow(String appointmentId) {
        synchronized (appointmentRepository) {
            Appointment appointment = findAppointmentById(appointmentId);
            appointment.markNoShow();
            appointmentRepository.update(appointment);
        }
    }
    
    public boolean isSlotOccupied(TimeSlot slot, List<Appointment> appointments) {
        for (int i = 0; i < appointments.size(); i++) {
            Appointment appointment = appointments.get(i);
            if (!"CANCELLED".equals(appointment.getStatus())
                    && !"NO_SHOW".equals(appointment.getStatus())) {
                TimeSlot existingSlot = new TimeSlot(appointment.getDateTime(), appointment.getEndTime());
                if (slot.overlaps(existingSlot)) {
                    return true;
                }
            }
        }
        return false;
    }

    public List<TimeSlot> getAllGeneratedSlots(String doctorId, LocalDate date) {
        Doctor doctor = userService.findDoctorById(doctorId);
        return doctor.getTimeSlots(date);
    }

    public List<TimeSlot> getAvailableSlots(String doctorId, LocalDate date) {
        List<TimeSlot> allSlots = getAllGeneratedSlots(doctorId, date);
        List<Appointment> dailyAppointments = getDailySchedule(doctorId, date);
        List<TimeSlot> available = new ArrayList<>();
        for (int i = 0; i < allSlots.size(); i++) {
            TimeSlot slot = allSlots.get(i);
            if (!isSlotOccupied(slot, dailyAppointments)) {
                available.add(slot);
            }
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

    Doctor doctorFor(Appointment appointment) {
        return userService.findDoctorById(appointment.getDoctorId());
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
        if (start == null) throw new IllegalArgumentException("Select a date and time.");
        TimeSlot requested = new TimeSlot(start, start.plusMinutes(durationMinutes));

        if (!doctor.getTimeSlots(start.toLocalDate()).contains(requested)) {
            throw new IllegalArgumentException("Choose a complete generated slot for this doctor.");
        }

        if (!isSlotFree(String.valueOf(doctor.getId()), requested, ignoreAptId)) {
            throw new IllegalStateException("Doctor already has an appointment during this time slot.");
        }
    }

    private boolean isSlotFree(String doctorId, TimeSlot candidate, String ignoreAptId) {
        List<Appointment> all = appointmentRepository.findAll();
        for (int i = 0; i < all.size(); i++) {
            Appointment existing = all.get(i);
            if (ignoreAptId != null && existing.getAppointmentId().equals(ignoreAptId)) {
                continue;
            }
            if (existing.getDoctorId().equals(doctorId)
                    && !"CANCELLED".equals(existing.getStatus())
                    && !"NO_SHOW".equals(existing.getStatus())) {
                TimeSlot existingSlot = new TimeSlot(existing.getDateTime(), existing.getEndTime());
                if (candidate.overlaps(existingSlot)) {
                    return false;
                }
            }
        }
        return true;
    }
}