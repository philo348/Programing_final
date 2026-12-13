package hospital.storage;

import hospital.patients.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class PatientFile {
    private final Path directory;

    public PatientFile(Path directory) { this.directory = directory; }

    public Patient register(PatientDetails details) throws IOException {
        return new Patient(directory, details);
    }
    public boolean exists(UUID id) { return Files.isRegularFile(directory.resolve(id + ".txt")); }
    public Patient load(UUID id) throws IOException { return Patient.load(directory, id); }

    // Keep only patient records in this directory. Ignore lock and temporary files.
    public List<UUID> ids() throws IOException {
        Files.createDirectories(directory);
        List<UUID> ids = new ArrayList<>();
        try (DirectoryStream<Path> paths = Files.newDirectoryStream(directory, "*.txt")) {
            for (Path path : paths) {
                String name = path.getFileName().toString();
                try {
                    ids.add(UUID.fromString(name.substring(0, name.length() - 4)));
                } catch (IllegalArgumentException e) {
                    throw new IOException("Unexpected patient file " + name, e);
                }
            }
        }
        return List.copyOf(ids);
    }
}
