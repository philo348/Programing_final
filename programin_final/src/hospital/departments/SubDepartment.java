package hospital.departments;

import hospital.users.Doctor;
import java.util.ArrayList;
import java.util.List;

public class SubDepartment implements DepartmentComponent {

    private final String name;
    private final List<Doctor> doctors;

    private final java.util.UUID id;

    public java.util.UUID getId() { return id; }

    public SubDepartment(String name) { this(java.util.UUID.randomUUID(), name); }

    public SubDepartment(java.util.UUID id, String name) {
        this.id = java.util.Objects.requireNonNull(id);

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                "Invalid department name"
            );
        }

        this.name = name.strip();
        this.doctors = new ArrayList<>();
    }

    public SubDepartment(DepartmentName name) {

        this(name == null ? null : name.toString());
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public List<Doctor> getDoctors() {
        return List.copyOf(doctors);
    }

    @Override
    public void addDoctor(Doctor doctor) {

        if (doctor == null) {
            throw new IllegalArgumentException(
                "Doctor cannot be null"
            );
        }

        if (!doctors.contains(doctor)) {

            doctors.add(doctor);
            doctor.setDepartment(this);
        }
    }

    @Override
    public void removeDoctor(Doctor doctor) {

        if (doctors.remove(doctor)) {

            if (doctor.getDepartment() == this) {
                doctor.setDepartment(null);
            }
        }
    }
    
    @Override
        public List<Doctor> getDirectDoctors() {
            return getDoctors();
        }
}