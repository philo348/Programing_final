
package appointments;



import java.io.Serializable;


public class CompletedState implements AppointmentStatus, Serializable {
    private static final long serialVersionUID = 1L;

    @Override
    public String getStatusName() {
        return "COMPLETED";
    }

    @Override
    public void checkIn(Appointment appointment) {
        throw new IllegalStateException("Appointment is already completed.");
    }

    @Override
    public void complete(Appointment appointment) {
        throw new IllegalStateException("Appointment is already completed.");
    }

    @Override
    public void cancel(Appointment appointment) {
        throw new IllegalStateException("Cannot cancel a completed appointment.");
    }
    
    @Override
    public void markNoShow(Appointment appointment) {
        throw new IllegalStateException("Appointment is already completed.");
    }
    
    @Override
    public void startConsultation(Appointment appointment) {
        throw new IllegalStateException("Appointment is already completed.");
    }
}