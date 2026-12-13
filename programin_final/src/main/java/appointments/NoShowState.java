package appointments;

import java.io.Serializable;

public class NoShowState implements AppointmentStatus, Serializable {
    private static final long serialVersionUID = 1L;

    @Override
    public String getStatusName() { return "NO_SHOW"; }

    @Override
    public void checkIn(Appointment appointment) {
        throw new IllegalStateException("Cannot check in a NO_SHOW appointment.");
    }

    @Override
    public void startConsultation(Appointment appointment) {
        throw new IllegalStateException("Cannot start a NO_SHOW appointment.");
    }

    @Override
    public void complete(Appointment appointment) {
        throw new IllegalStateException("Cannot complete a NO_SHOW appointment.");
    }

    @Override
    public void cancel(Appointment appointment) {
        throw new IllegalStateException("Appointment is already marked NO_SHOW.");
    }

    @Override
    public void markNoShow(Appointment appointment) {
        throw new IllegalStateException("Appointment is already marked NO_SHOW.");
    }
}