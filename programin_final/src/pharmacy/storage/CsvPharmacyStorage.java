package pharmacy.storage;

import pharmacy.model.MedicationBatch;
import java.io.File;
import java.nio.file.*;
import java.io.BufferedWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Scanner;

// Saves and loads batches in a comma-delimited CSV file using File, Scanner, and PrintWriter (SRP)
public class CsvPharmacyStorage implements PharmacyStorage {
    private static final String HEADER =
            "medicationName,price,count,batchCount,expirationDate,temperature";

    private final File file;

    public CsvPharmacyStorage(String filePath) {
        this.file = new File(filePath);
    }

    public File getFile() {
        return file;
    }

    @Override
    public ArrayList<MedicationBatch> load() throws IOException {
        ArrayList<MedicationBatch> batches = new ArrayList<>();

        if (!file.exists()) {
            save(batches);
            return batches;
        }

        try (Scanner scanner = new Scanner(file)) {
            boolean isFirstLine = true;
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (line.isEmpty()) continue;
                if (isFirstLine && line.equalsIgnoreCase(HEADER)) {
                    isFirstLine = false;
                    continue;
                }
                isFirstLine = false;
                batches.add(MedicationBatch.fromCsvLine(line));
            }
            if (scanner.ioException() != null) throw scanner.ioException();
        }
        return batches;
    }

    @Override
    public void save(ArrayList<MedicationBatch> batches) throws IOException {
        if (file.getParentFile() != null && !file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }

        Path path = file.toPath().toAbsolutePath();
        Path temp = Files.createTempFile(path.getParent(), "inventory-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp, java.nio.charset.Charset.defaultCharset())) {
                writer.write(HEADER);
                writer.newLine();
                for (MedicationBatch batch : batches) {
                    writer.write(batch.toCsvLine());
                    writer.newLine();
                }
            }
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
