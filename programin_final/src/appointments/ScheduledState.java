
package appointments;


import java.io.Serializable;


public class ScheduledState implements AppointmentStatus, Serializable {
    private static final long serialVersionUID = 1L;

    @Override
    public String getStatusName() {
        return "BOOKED";
    }

    @Override
    public void checkIn(Appointment appointment) {
        appointment.setState(new CheckedInState());
    }
    
    @Override
    public void startConsultation(Appointment appointment) {
        throw new IllegalStateException("Patient must check in before starting consultation.");
    }

    @Override
    public void complete(Appointment appointment) {
        throw new IllegalStateException("Cannot complete an appointment before the patient checks in.");
    }

    @Override
    public void cancel(Appointment appointment) {
        appointment.setState(new CancelledState());
    }
    
    @Override
    public void markNoShow(Appointment appointment) {
        appointment.setState(new NoShowState());
    }
}