
package appointments;



import java.io.Serializable;

public class InProgressState implements AppointmentStatus, Serializable {
    private static final long serialVersionUID = 1L;

    @Override
    public String getStatusName() { return "IN_PROGRESS"; }

    @Override
    public void checkIn(Appointment appointment) {
        throw new IllegalStateException("Consultation is already in progress.");
    }

    @Override
    public void startConsultation(Appointment appointment) {
        throw new IllegalStateException("Consultation is already in progress.");
    }

    @Override
    public void complete(Appointment appointment) {
        appointment.setState(new CompletedState());
    }

    @Override
    public void cancel(Appointment appointment) {
        throw new IllegalStateException("Cannot cancel a consultation that is already in progress.");
    }

    @Override
    public void markNoShow(Appointment appointment) {
        throw new IllegalStateException("Cannot mark an in-progress consultation as NO_SHOW.");
    }
}