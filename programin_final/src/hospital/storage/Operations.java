package hospital.storage;

import appointments.Appointment;

import billing.Invoice;

import services.*;
import services.contracts.Prescription;

import java.io.*;
import java.nio.file.*;
import java.util.*;

// Queue entries and appointments share one object stream to preserve identity.
final class Operations implements Serializable {
    private static final long serialVersionUID = 1L;
    final List<Appointment> appointments = new ArrayList<>();
    final QueueService queue = new QueueService();
    final List<Invoice> invoices = new ArrayList<>();
    final List<Prescription> orders = new ArrayList<>();
    final List<PharmacyService.Fill> fills = new ArrayList<>();
    final Map<String, String> billed = new HashMap<>();
    final Map<String, Double> fees = new HashMap<>();
    final Set<String> catalog = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
    List<String> activity = List.of();

    static Operations read(Path path) throws IOException {
        if (Files.notExists(path)) return new Operations();
        try (var in = new ObjectInputStream(Files.newInputStream(path))) {
            in.setObjectInputFilter(
                    ObjectInputFilter.Config.createFilter(
                            "maxdepth=64;maxrefs=2000000;maxarray=1000000;java.base/java.lang.*;java.base/java.time.*;"
                                + "java.base/java.util.*;billing.*;appointments.*;pharmacy.model.MedicationOrder*;"
                                + "services.QueueService;services.PharmacyService$Fill;hospital.storage.Operations;!*"));
            return (Operations) in.readObject();
        } catch (ClassNotFoundException | ClassCastException ex) {
            throw new IOException("Incompatible operations file", ex);
        }
    }

    void write(Path path) throws IOException {
        try (var out = new ObjectOutputStream(Files.newOutputStream(path))) {
            out.writeObject(this);
        }
    }
}
