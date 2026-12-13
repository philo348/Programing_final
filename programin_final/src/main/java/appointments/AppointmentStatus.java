
package appointments;

import java.io.Serializable;

public interface AppointmentStatus extends Serializable {
    String getStatusName();
    void checkIn(Appointment appointment);
    void complete(Appointment appointment);
    void cancel(Appointment appointment);
    void startConsultation(Appointment appointment);
    void markNoShow(Appointment appointment);
}