package hospital.users;

import hospital.departments.DepartmentComponent;
import java.math.BigDecimal;
import hospital.schedules.WorkingSchedule;
import hospital.schedules.WorkingShift;
import hospital.schedules.TimeSlot;

import java.time.LocalDate;
import java.util.List;

public final class Doctor extends User {

    private String specialty;
    private BigDecimal consultationFee;
    private int appointmentDuration;
    private boolean active;
    private DepartmentComponent department;
    private final WorkingSchedule schedule;

    Doctor(int id, String name,
       String username, hospital.security.PasswordHash password) {

        super(id, name, username, password);

        this.active = false;
        this.consultationFee = BigDecimal.ZERO;
        this.appointmentDuration = 0;
        this.schedule = new WorkingSchedule();
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {

        if (specialty == null || specialty.isBlank()) {
            throw new IllegalArgumentException(
                "Invalid specialty"
            );
        }

        this.specialty = specialty.strip();
    }

    public BigDecimal getConsultationFee() {
        return consultationFee;
    }

    public void setConsultationFee(BigDecimal consultationFee) {

        if (consultationFee == null ||
            consultationFee.signum() < 0) {

            throw new IllegalArgumentException(
                "Invalid consultation fee"
            );
        }

        this.consultationFee = consultationFee;
    }

    public int getAppointmentDuration() {
        return appointmentDuration;
    }

    public void setAppointmentDuration(int appointmentDuration) {

        if (appointmentDuration <= 0) {
            throw new IllegalArgumentException(
                "Invalid appointment duration"
            );
        }

        this.appointmentDuration = appointmentDuration;
    }

    public boolean isActive() {
        return active;
    }

    public void activate() {

        if (specialty == null ||
            department == null ||
            appointmentDuration <= 0 ||
            schedule.getShifts().isEmpty()) {

            throw new IllegalStateException(
                "Doctor information is incomplete"
            );
        }

        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }
    
    public DepartmentComponent getDepartment() {
        return department;
    }

    public void setDepartment(DepartmentComponent department) {

        if (this.department == department) {
            return;
        }

        DepartmentComponent oldDepartment = this.department;

        this.department = department;
        if (department == null) deactivate();

        if (oldDepartment != null) {
            oldDepartment.removeDoctor(this);
        }

        if (department != null) {
            department.addDoctor(this);
        }
    }
    
    public void addShift(WorkingShift shift) {
        schedule.addShift(shift);
    }

    public void removeShift(WorkingShift shift) {
        schedule.removeShift(shift);
        if (schedule.getShifts().isEmpty()) deactivate();
    }

    public List<WorkingShift> getShifts() {
        return schedule.getShifts();
    }

    public boolean isWorkingAt(TimeSlot slot) {
        return active && schedule.isWorkingAt(slot);
    }

    public List<TimeSlot> getTimeSlots(LocalDate date) {

        if (!active) {
            return List.of();
        }

        return schedule.generateTimeSlots(
            date, appointmentDuration
        );
    }
}