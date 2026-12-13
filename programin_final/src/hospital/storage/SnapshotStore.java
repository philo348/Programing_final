package hospital.storage;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

// Isolate the existing file writers. Only a complete snapshot becomes visible.
final class SnapshotStore implements AutoCloseable {
    final Path work, file;
    private String version;

    SnapshotStore(Path directory) throws IOException {
        Files.createDirectories(directory);
        file = directory.resolve("clinic.zip");
        work = Files.createTempDirectory(directory, "session-");
    }

    private String version() throws IOException {
        if (Files.notExists(file)) return null;
        try (var zip = new ZipFile(file.toFile())) {
            if (zip.getComment() == null) throw new IOException("Missing snapshot version.");
            return zip.getComment();
        }
    }

    void restore() throws IOException {
        AtomicFile.locked(
                file,
                () -> {
                    version = version();
                    if (version == null) return null;
                    try (var in = new ZipInputStream(Files.newInputStream(file))) {
                        ZipEntry entry;
                        while ((entry = in.getNextEntry()) != null) {
                            String key = entry.getName();
                            if (!key.matches(
                                    "hospital[.]zip|inventory[.]csv|operations[.]bin|patients/[0-9a-f-]{36}[.]txt"))
                                throw new IOException("Unexpected snapshot entry.");
                            Path target = work.resolve(key);
                            Files.createDirectories(target.getParent());
                            Files.copy(in, target);
                        }
                    }
                    for (String key : List.of("hospital.zip", "inventory.csv", "operations.bin"))
                        if (!Files.isRegularFile(work.resolve(key)))
                            throw new IOException("Missing " + key);
                    return null;
                });
    }

    void commit() throws IOException {
        String next = UUID.randomUUID().toString();
        var bytes = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(bytes);
                var paths = Files.walk(work)) {
            zip.setComment(next);
            for (Path path : paths.filter(Files::isRegularFile).toList()) {
                String key = work.relativize(path).toString().replace(File.separatorChar, '/');
                if (key.endsWith(".lock") || key.endsWith(".tmp")) continue;
                zip.putNextEntry(new ZipEntry(key));
                Files.copy(path, zip);
                zip.closeEntry();
            }
        }
        AtomicFile.locked(
                file,
                () -> {
                    if (!Objects.equals(version, version()))
                        throw new IOException("Another session saved changes. Reload and retry.");
                    AtomicFile.replace(file, bytes.toByteArray());
                    version = next;
                    return null;
                });
    }

    public void close() throws IOException {
        if (Files.exists(work))
            try (var paths = Files.walk(work)) {
                for (var path : paths.sorted(Comparator.reverseOrder()).toList())
                    Files.deleteIfExists(path);
            }
    }
}
