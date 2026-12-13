
package appointments;


import java.io.Serializable;


public class CancelledState implements AppointmentStatus, Serializable {
    private static final long serialVersionUID = 1L;

    @Override
    public String getStatusName() {
        return "CANCELLED";
    }

    @Override
    public void checkIn(Appointment appointment) {
        throw new IllegalStateException("Cannot check in a cancelled appointment.");
    }

    @Override
    public void complete(Appointment appointment) {
        throw new IllegalStateException("Cannot complete a cancelled appointment.");
    }

    @Override
    public void cancel(Appointment appointment) {
        throw new IllegalStateException("Appointment is already cancelled.");
    }
    
    @Override
    public void markNoShow(Appointment appointment) {
        throw new IllegalStateException("Appointment is already cancelled.");
    }
    
    @Override
    public void startConsultation(Appointment appointment) {
        throw new IllegalStateException("Appointment is already cancelled.");
    }
}
