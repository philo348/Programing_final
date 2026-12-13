package hospital.storage;

import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

// Properties escape separators and newlines. All text entries use UTF-8.
final class Fields {
    private final Properties values = new Properties();

    void put(String key, Object value) { values.setProperty(key, value.toString()); }

    String get(String key) throws IOException {
        String value = values.getProperty(key);
        if (value == null) throw new IOException("Missing field " + key);
        return value;
    }
    int number(String key) throws IOException { return Integer.parseInt(get(key)); }
    int count(String key) throws IOException {
        int n = number(key);
        if (n < 0) throw new IOException("Invalid count " + key);
        return n;
    }
    boolean flag(String key) throws IOException {
        return switch (get(key)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IOException("Expected boolean for " + key);
        };
    }

    byte[] bytes() throws IOException {
        StringWriter text = new StringWriter();
        values.store(text, null);
        return text.toString().getBytes(StandardCharsets.UTF_8);
    }
    static Fields read(Map<String, byte[]> entries, String name) throws IOException {
        byte[] data = entries.remove(name);
        if (data == null) throw new IOException("Missing entry " + name);
        Fields fields = new Fields();
        fields.values.load(new StringReader(new String(data, StandardCharsets.UTF_8)));
        return fields;
    }
}
