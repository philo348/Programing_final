package hospital.departments;

import hospital.users.Doctor;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.LinkedHashSet;

public class Department implements DepartmentComponent {

    private final String name;
    private final List<Doctor> doctors;

    private final List<DepartmentComponent> children;

    private final java.util.UUID id;

    public java.util.UUID getId() { return id; }

    public Department(String name) { this(java.util.UUID.randomUUID(), name); }

    public Department(java.util.UUID id, String name) {
        this.id = java.util.Objects.requireNonNull(id);

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                "Invalid department name"
            );
        }

        this.name = name.strip();
        this.doctors = new ArrayList<>();
        this.children = new ArrayList<>();
    }

    public Department(DepartmentName name) {

        this(name == null ? null : name.toString());
    }

    @Override
    public String getName() {
        return name;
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

    public void addSubDepartment(DepartmentComponent child) {

        if (child == null || child == this) {
            throw new IllegalArgumentException(
                "Invalid subdepartment"
            );
        }

        if (child instanceof Department department &&
            department.containsDepartment(this)) {

            throw new IllegalArgumentException(
                "Circular department hierarchy"
            );
        }

        if (!children.contains(child)) {
            children.add(child);
        }
    }

    public void removeSubDepartment(DepartmentComponent child) {
        children.remove(child);
    }

    public List<DepartmentComponent> getSubDepartments() {
        return List.copyOf(children);
    }

   @Override
    public List<Doctor> getDoctors() {

        Set<Doctor> allDoctors = 
            new LinkedHashSet<>(getDirectDoctors());

        for (DepartmentComponent child : children) {

            allDoctors.addAll(child.getDoctors());
        }

        return List.copyOf(allDoctors);
    }

    private boolean containsDepartment(
            DepartmentComponent target) {

        if (children.contains(target)) {
            return true;
        }

        for (DepartmentComponent child : children) {

            if (child instanceof Department department &&
                department.containsDepartment(target)) {

                return true;
            }
        }

        return false;
    }
    
    @Override
    public List<Doctor> getDirectDoctors() {
        return List.copyOf(doctors);
    }
}