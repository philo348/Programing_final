package hospital.patients;

import java.time.LocalDate;

// Only legacy records may omit both doctor fields. HistoryFile.append requires both.
public record Visit(LocalDate appointmentDate, Integer doctorId, String doctorName,
                    String symptoms, String vitalSigns, String diagnosis,
                    String notes, String testsDone, String prescription) {
    public Visit {
        if (appointmentDate == null || appointmentDate.isAfter(LocalDate.now()))
            throw new IllegalArgumentException("Invalid visit date");
        doctorName = clean(doctorName);
        if (doctorId == null ? !doctorName.isEmpty() : doctorId <= 0 || doctorName.isEmpty())
            throw new IllegalArgumentException("Invalid doctor");
        symptoms = clean(symptoms);
        vitalSigns = clean(vitalSigns);
        diagnosis = clean(diagnosis);
        notes = clean(notes);
        testsDone = clean(testsDone);
        prescription = clean(prescription);
        if (symptoms.isEmpty() && diagnosis.isEmpty() && notes.isEmpty())
            throw new IllegalArgumentException("Visit details required");
    }
    private static String clean(String value) {
        return value == null ? "" : value.replaceAll("\\R", " ").strip();
    }
}
