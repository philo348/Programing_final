package hospital.patients;

import java.time.LocalDate;

public record PatientDetails(String name, String phone, String address,
                             LocalDate dateOfBirth, String emergencyContact) {
    public PatientDetails {
        name = required(name);
        phone = required(phone);
        address = required(address);
        emergencyContact = required(emergencyContact);
        if (dateOfBirth == null || dateOfBirth.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Invalid date of birth.");
        }
    }

    private static String required(String value) {
        if (value == null || value.isBlank() || value.matches("(?s).*\\R.*")) { //The string contains a line break.
            throw new IllegalArgumentException("Enter a nonempty, single-line value.");
        }
        return value.strip();
    }
}
