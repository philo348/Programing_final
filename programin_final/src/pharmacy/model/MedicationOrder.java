package pharmacy.model;

import appointments.Appointment;

import services.contracts.*;

import java.io.Serializable;
import java.util.*;

public final class MedicationOrder implements Prescription, Serializable {
    private static final long serialVersionUID = 1L;

    public record Line(
            String medicine,
            int quantity,
            String dose,
            String frequency,
            String duration,
            String instructions)
            implements PrescriptionItem, Serializable {
        public Line {
            medicine = medicine.strip();
            if (medicine.contains(",") || medicine.contains("\n") || medicine.contains("\r"))
                throw new IllegalArgumentException(
                        "Use a medicine name without commas or line breaks.");
            if (quantity < 1
                    || medicine.isEmpty()
                    || dose.isBlank()
                    || frequency.isBlank()
                    || duration.isBlank())
                throw new IllegalArgumentException(
                        "Enter medicine, units, dose, frequency and duration.");
        }

        public String getMedicineName() {
            return medicine;
        }

        public int getQuantity() {
            return quantity;
        }

        public String toString() {
            return medicine
                    + " × "
                    + quantity
                    + " • "
                    + dose
                    + ", "
                    + frequency
                    + ", "
                    + duration
                    + (instructions.isBlank() ? "" : " — " + instructions);
        }
    }

    public final String patientId, doctorId, appointmentId;
    private final List<Line> lines;
    private String status = "PENDING";

    public MedicationOrder(Appointment appointment, List<Line> lines) {
        patientId = appointment.getPatientId();
        doctorId = appointment.getDoctorId();
        appointmentId = appointment.getAppointmentId();
        this.lines = List.copyOf(lines);
        if (lines.isEmpty()) throw new IllegalArgumentException("An order needs medication.");
    }

    public List<Line> getItems() {
        return lines;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPrescriptionId() {
        return "RX-" + appointmentId;
    }

    public String asText() {
        return getPrescriptionId()
                + "  "
                + String.join(" | ", lines.stream().map(Line::toString).toList());
    }
}
