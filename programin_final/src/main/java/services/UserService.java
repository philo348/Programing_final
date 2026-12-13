
package services;



import factories.UserFactory;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import storage.UserRepository;
import users.Doctor;
import users.User;

public class UserService {
    private UserRepository userRepository;
    private List<String> departments;
    private User currentUser;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.departments = new ArrayList<>();
        seedDefaultDepartments();
    }

    private void seedDefaultDepartments() {
        departments.add("Cardiology");
        departments.add("Pediatrics");
        departments.add("Dermatology");
        departments.add("Neurology");
        departments.add("Orthopedics");
        departments.add("General Medicine");
        departments.add("Dentistry");
    }

    public User login(String username, String password) {
        List<User> allUsers = userRepository.findAll();
        for (int i = 0; i < allUsers.size(); i++) {
            User u = allUsers.get(i);
            if (u.getUsername().equalsIgnoreCase(username) && u.checkPassword(password)) {
                if (!u.isActive()) {
                    throw new IllegalStateException("This user account has been deactivated.");
                }
                this.currentUser = u;
                return u;
            }
        }
        throw new IllegalArgumentException("Invalid username or password.");
    }

    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public User registerUser(String role, String id, String name, String username, String password) {
        requireAdmin();
        if (findUserByUsername(username) != null) {
            throw new IllegalArgumentException("Username already exists: " + username);
        }
        User newUser = UserFactory.createUser(role, id, name, username, password);
        userRepository.save(newUser);
        return newUser;
    }

    public Doctor addDoctor(String id, String name, String username, String password,
                            String department, String specialty, LocalTime workStart,
                            LocalTime workEnd, int slotMinutes, double consultationFee) {
        requireAdmin();
        if (!departments.contains(department)) {
            departments.add(department);
        }
        Doctor doctor = (Doctor) UserFactory.createUser("DOCTOR", id, name, username, password);
        doctor.setDepartment(department);
        doctor.setSpecialty(specialty);
        doctor.setWorkStart(workStart);
        doctor.setWorkEnd(workEnd);
        doctor.setAppointmentDurationMinutes(slotMinutes);
        doctor.setConsultationFee(consultationFee);
        userRepository.save(doctor);
        return doctor;
    }

    public void deactivateDoctor(String doctorId) {
        requireAdmin();
        Doctor doctor = findDoctorById(doctorId);
        doctor.setActive(false);
        userRepository.update(doctor);
    }

    public void addDepartment(String departmentName) {
        requireAdmin();
        if (departmentName == null || departmentName.trim().isEmpty()) {
            throw new IllegalArgumentException("Department name cannot be empty.");
        }
        for (int i = 0; i < departments.size(); i++) {
            if (departments.get(i).equalsIgnoreCase(departmentName.trim())) {
                throw new IllegalArgumentException("Department already exists.");
            }
        }
        departments.add(departmentName.trim());
    }

    public List<String> getDepartments() {
        return new ArrayList<>(departments);
    }

    public Doctor findDoctorById(String doctorId) {
        List<User> all = userRepository.findAll();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) instanceof Doctor && all.get(i).getId().equals(doctorId)) {
                return (Doctor) all.get(i);
            }
        }
        throw new IllegalArgumentException("Doctor not found: " + doctorId);
    }

    public List<Doctor> getActiveDoctorsByDepartment(String department) {
        List<Doctor> result = new ArrayList<>();
        List<User> all = userRepository.findAll();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) instanceof Doctor) {
                Doctor d = (Doctor) all.get(i);
                if (d.isActive() && d.getDepartment().equalsIgnoreCase(department)) {
                    result.add(d);
                }
            }
        }
        return result;
    }

    public User findUserByUsername(String username) {
        List<User> all = userRepository.findAll();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getUsername().equalsIgnoreCase(username)) {
                return all.get(i);
            }
        }
        return null;
    }

    private void requireAdmin() {
        if (currentUser != null && !"ADMINISTRATOR".equalsIgnoreCase(currentUser.getRole())) {
            throw new SecurityException("Unauthorized: Administrator privileges required.");
        }
    }
}