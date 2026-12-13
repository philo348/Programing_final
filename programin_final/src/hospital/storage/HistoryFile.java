package hospital.storage;

import hospital.patients.*;
import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class HistoryFile {
    private final Path path;
    private final UUID id;
    private record History(PatientDetails details, List<Visit> visits, String text) {}

    public HistoryFile(Path directory, UUID id) {
        this.id = id;
        path = directory.resolve(id + ".txt");
    }

    private String header(PatientDetails p) {
        return "Patient ID: " + id + "\nName: " + p.name() + "\nPhone: " + p.phone()
                + "\nAddress: " + p.address() + "\nDate of birth: " + p.dateOfBirth()
                + "\nEmergency contact: " + p.emergencyContact() + "\n";
    }

    public void create(PatientDetails details) throws IOException {
        AtomicFile.locked(path, () -> {
            if (!Files.notExists(path)) throw new FileAlreadyExistsException(path.toString());
            AtomicFile.replace(path, header(details).getBytes(UTF_8));
            return null;
        });
    }

    public void updatePatientDetails(PatientDetails details) throws IOException {
        AtomicFile.locked(path, () -> {
            String old = parse().text();
            int start = 0;
            for (int i = 0; i < 6; i++) start = old.indexOf('\n', start) + 1;
            AtomicFile.replace(path, (header(details) + old.substring(start)).getBytes(UTF_8));
            return null;
        });
    }

    public void append(Visit v) throws IOException {
        if (v.doctorId() == null) throw new IllegalArgumentException("Doctor required for new visits");
        String entry = "\nAppointment date: " + v.appointmentDate()
                + "\nDoctor ID: " + v.doctorId() + "\nDoctor name: " + v.doctorName()
                + "\nSymptoms: " + v.symptoms() + "\nVital signs: " + v.vitalSigns()
                + "\nDiagnosis: " + v.diagnosis() + "\nNotes: " + v.notes()
                + "\nTests done: " + v.testsDone() + "\nPrescription: " + v.prescription() + "\n";
        AtomicFile.locked(path, () -> {
            AtomicFile.replace(path, (parse().text() + entry).getBytes(UTF_8));
            return null;
        });
    }

    public String read() throws IOException { return Files.readString(path); }
    public PatientDetails load() throws IOException { return parse().details(); }
    public int getVisitCount() throws IOException { return parse().visits().size(); }

    public Visit getVisit(int offset) throws IOException {
        List<Visit> visits = parse().visits();
        if (offset < 0 || offset >= visits.size()) return null;
        return visits.get(visits.size() - 1 - offset);
    }

    private History parse() throws IOException {
        String text = read().replace("\r\n", "\n").replace('\r', '\n');
        if (!text.endsWith("\n")) text += "\n";
        Iterator<String> lines = text.lines().iterator();
        try {
            if (!field(lines, "Patient ID: ").equals(id.toString()))
                throw new IOException("Mismatched patient ID");
            PatientDetails details = new PatientDetails(field(lines, "Name: "), field(lines, "Phone: "),
                    field(lines, "Address: "), LocalDate.parse(field(lines, "Date of birth: ")),
                    field(lines, "Emergency contact: "));
            List<Visit> visits = new ArrayList<>();
            while (lines.hasNext()) {
                if (!lines.next().isEmpty()) throw new IOException("Missing visit separator");
                LocalDate date = LocalDate.parse(field(lines, "Appointment date: "));
                String next = lines.next();
                Integer doctorId = null;
                String doctorName = "";
                // Older files place Symptoms immediately after the date.
                if (next.startsWith("Doctor ID: ")) {
                    doctorId = Integer.valueOf(value(next, "Doctor ID: "));
                    doctorName = field(lines, "Doctor name: ");
                    next = lines.next();
                }
                visits.add(new Visit(date, doctorId, doctorName, value(next, "Symptoms: "),
                        field(lines, "Vital signs: "), field(lines, "Diagnosis: "),
                        field(lines, "Notes: "), field(lines, "Tests done: "), field(lines, "Prescription: ")));
            }
            return new History(details, visits, text);
        } catch (NoSuchElementException | IllegalArgumentException | DateTimeException e) {
            throw new IOException("Invalid patient record " + id, e);
        }
    }

    private static String field(Iterator<String> lines, String label) throws IOException {
        return value(lines.next(), label);
    }
    private static String value(String line, String label) throws IOException {
        if (!line.startsWith(label)) throw new IOException("Expected " + label);
        return line.substring(label.length());
    }
}
