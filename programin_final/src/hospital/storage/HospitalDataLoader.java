package hospital.storage;

import hospital.departments.DepartmentComponent;
import hospital.users.*;
import java.io.*;
import java.nio.file.*;
import java.time.DateTimeException;
import java.util.*;
import java.util.zip.*;

public final class HospitalDataLoader {
    private final Path file;

    public HospitalDataLoader(Path directory) {
        file = directory.resolve("hospital.zip");
    }

    public record Data(long revision, Map<Integer, User> users,
                       Map<UUID, DepartmentComponent> departments) {
        public Data {
            users = Collections.unmodifiableMap(new LinkedHashMap<>(users));
            departments = Collections.unmodifiableMap(new LinkedHashMap<>(departments));
        }
    }

    public Data load() throws IOException {
        return AtomicFile.locked(file, this::readCurrent);
    }

    // Always supply the complete account and department collections.
    // expectedRevision must come from load() or the last successful save().
    public long save(long expectedRevision, Collection<? extends User> users,
                     Collection<? extends DepartmentComponent> departments) throws IOException {
        return AtomicFile.locked(file, () -> {
            long revision = readCurrent().revision();
            if (revision != expectedRevision)
                throw new IOException("Another session saved changes. Reload before editing.");
            Map<Integer, User> accounts = UserFile.index(users);
            Map<UUID, DepartmentComponent> nodes = DepartmentFile.collect(departments);
            for (DepartmentComponent node : nodes.values())
                for (Doctor doctor : node.getDirectDoctors())
                    if (accounts.get(doctor.getId()) != doctor || doctor.getDepartment() != node)
                        throw new IOException("Missing or inconsistent doctor " + doctor.getId());

            Fields manifest = new Fields();
            manifest.put("version", 1);
            manifest.put("revision", revision + 1);
            Map<String, byte[]> entries = new LinkedHashMap<>();
            entries.put("manifest.properties", manifest.bytes());
            entries.put("departments.properties", DepartmentFile.save(nodes.values()));
            entries.put("users.properties", UserFile.save(accounts.values()));
            for (User user : accounts.values())
                if (user instanceof Doctor doctor)
                    entries.put(DoctorFile.filename(doctor.getId()), DoctorFile.save(doctor, nodes));

            // Check that everything can be restored before replacing the old file.
            decode(new LinkedHashMap<>(entries));
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            try (ZipOutputStream zip = new ZipOutputStream(buffer)) {
                for (var entry : entries.entrySet()) {
                    zip.putNextEntry(new ZipEntry(entry.getKey()));
                    zip.write(entry.getValue());
                    zip.closeEntry();
                }
            }
            AtomicFile.replace(file, buffer.toByteArray());
            return revision + 1;
        });
    }

    private Data readCurrent() throws IOException {
        if (Files.notExists(file)) return new Data(0, Map.of(), Map.of());
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try (ZipFile zip = new ZipFile(file.toFile())) {
            var items = zip.entries();
            while (items.hasMoreElements()) {
                ZipEntry entry = items.nextElement();
                try (InputStream stream = zip.getInputStream(entry)) {
                    byte[] data = stream.readAllBytes();
                    CRC32 crc = new CRC32();
                    crc.update(data);
                    if (crc.getValue() != entry.getCrc() || entries.put(entry.getName(), data) != null)
                        throw new IOException("Corrupt or duplicate entry " + entry.getName());
                }
            }
        }
        return decode(entries);
    }

    private Data decode(Map<String, byte[]> entries) throws IOException {
        try {
            Fields meta = Fields.read(entries, "manifest.properties");
            long revision = Long.parseLong(meta.get("revision"));
            if (meta.number("version") != 1 || revision < 1) throw new IOException("Invalid file version");
            var departments = DepartmentFile.load(Fields.read(entries, "departments.properties"));
            var users = UserFile.load(Fields.read(entries, "users.properties"));
            for (User user : users.values())
                if (user instanceof Doctor doctor)
                    DoctorFile.load(Fields.read(entries, DoctorFile.filename(doctor.getId())), doctor, departments);
            if (!entries.isEmpty()) throw new IOException("Unexpected records " + entries.keySet());
            return new Data(revision, users, departments);
        } catch (IllegalArgumentException | IllegalStateException | DateTimeException e) {
            throw new IOException("Invalid hospital record", e);
        }
    }
}
