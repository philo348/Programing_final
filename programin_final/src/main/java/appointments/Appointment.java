
package appointments;


import java.io.Serializable;
import java.time.LocalDateTime;


public class Appointment implements Serializable {
    private static final long serialVersionUID = 1L;

    private String appointmentId;
    private String patientId;
    private String doctorId;
    private String departmentId;
    private LocalDateTime dateTime;
    private int durationMinutes;
    private AppointmentStatus state;

    public Appointment(String appointmentId, String patientId, String doctorId,
                       String departmentId, LocalDateTime dateTime, int durationMinutes) {
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.departmentId = departmentId;
        this.dateTime = dateTime;
        this.durationMinutes = durationMinutes;
        this.state = new ScheduledState();
    }

    public void reschedule(LocalDateTime newDateTime) {
        if (!"BOOKED".equals(state.getStatusName())) {
            throw new IllegalStateException("Only BOOKED appointments can be rescheduled.");
        }
        this.dateTime = newDateTime;
    }
    
    public void markNoShow() { state.markNoShow(this); }
    
    public void startConsultation() { state.startConsultation(this); }
    
    public void checkIn() {
        state.checkIn(this);
    }

    public void complete() {
        state.complete(this);
    }

    public void cancel() {
        state.cancel(this);
    }

    public LocalDateTime getEndTime() {
        return dateTime.plusMinutes(durationMinutes);
    }

    public String getAppointmentId() { return appointmentId; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public String getDepartmentId() { return departmentId; }
    public LocalDateTime getDateTime() { return dateTime; }
    public int getDurationMinutes() { return durationMinutes; }
    public String getStatus() { return state.getStatusName(); }
    public void setState(AppointmentStatus state) { this.state = state; }
}