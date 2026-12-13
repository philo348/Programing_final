package hospital.departments;

import hospital.users.Doctor;
import java.util.List;

public interface DepartmentComponent {
    java.util.UUID getId();
    List<Doctor> getDirectDoctors();
    String getName();

    List<Doctor> getDoctors();

    void addDoctor(Doctor doctor);

    void removeDoctor(Doctor doctor);
}