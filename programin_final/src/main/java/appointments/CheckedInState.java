
package appointments;



import java.io.Serializable;


public class CheckedInState implements AppointmentStatus, Serializable {
    private static final long serialVersionUID = 1L;

    @Override
    public String getStatusName() {
        return "CHECKED_IN";
    }

    @Override
    public void checkIn(Appointment appointment) {
        throw new IllegalStateException("Patient is already checked in.");
    }
    
    @Override
    public void startConsultation(Appointment appointment) {
        appointment.setState(new InProgressState());
    }

    @Override
    public void complete(Appointment appointment) {
        appointment.setState(new CompletedState());
    }

    @Override
    public void cancel(Appointment appointment) {
        appointment.setState(new CancelledState());
    }
    
    @Override
    public void markNoShow(Appointment appointment) {
        throw new IllegalStateException("Cannot mark an already checked-in patient as NO_SHOW.");
    }
}