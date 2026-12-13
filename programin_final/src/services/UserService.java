package services;

import hospital.users.UserFactory;
import hospital.schedules.WorkingSchedule;
import hospital.schedules.WorkingShift;
import java.util.ArrayList;
import java.util.List;
import hospital.users.Doctor;
import hospital.users.User;
import hospital.users.Administrator;
import hospital.departments.Department;
import hospital.departments.DepartmentComponent;
import java.math.BigDecimal;
import java.util.Locale;

public class UserService {
    private Repository<User> userRepository;
    private List<DepartmentComponent> departments;
    private User currentUser;

    public UserService(Repository<User> userRepository) {
        this.userRepository = userRepository;
        this.departments = new ArrayList<>();
        seedDefaultDepartments();
    }

    public UserService(Repository<User> repository, java.util.Collection<DepartmentComponent> saved) {
        userRepository = repository;
        departments = new ArrayList<>(saved);
    }

    public void addSpecialty(Department parent, String name) {
        requireAdmin();
        if (!departments.contains(parent) || name.isBlank() ||
                departments.stream().anyMatch(d -> d.getName().equalsIgnoreCase(name.strip())))
            throw new IllegalArgumentException("Choose a parent and a unique specialty name.");
        var child = new hospital.departments.SubDepartment(name.strip());
        parent.addSubDepartment(child);
        departments.add(child);
    }

    private void seedDefaultDepartments() {
        departments.add(new Department("Cardiology"));
        departments.add(new Department("Pediatrics"));
        departments.add(new Department("Dermatology"));
        departments.add(new Department("Neurology"));
        departments.add(new Department("Orthopedics"));
        departments.add(new Department("General Medicine"));
        departments.add(new Department("Dentistry"));
    }

    public User login(String username, String password) {
        currentUser = null;
        List<User> allUsers = userRepository.findAll();
        for (int i = 0; i < allUsers.size(); i++) {
            User u = allUsers.get(i);
            if (u.getUsername().equalsIgnoreCase(username) && u.matchesPassword(password)) {
                if (u instanceof Doctor doctor && !doctor.isActive()) {
                    throw new IllegalStateException("This user account has been deactivated.");
                }
                this.currentUser = u;
                return u;
            }
        }
        throw new IllegalArgumentException("Invalid username or password.");
    }

    public void edit(User user, String name, String username, String password) {
        requireAdmin();
        User other = findUserByUsername(username.strip());
        if (other != null && user != other) throw new IllegalArgumentException("Username already taken.");
        user.revise(name,username,password);
        userRepository.update(user);
    }

    public void resume(UserService previous) {
        User old = previous.getCurrentUser();
        if (old == null) return;
        User match = findUserByUsername(old.getUsername());
        if (match != null && old.getId() == match.getId() && old.getClass() == match.getClass()
                && old.encodedPassword().equals(match.encodedPassword())
                && (!(match instanceof Doctor d) || d.isActive())) currentUser = match;
    }

    public void logout() {
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public User registerUser(String role, int id, String name, String username, String password) {
        requireAdmin();
        checkNewAccount(id, username);
        User newUser = UserFactory.valueOf(role.toUpperCase(Locale.ROOT)).createUser(id, name, username, password);
        userRepository.save(newUser);
        return newUser;
    }

    public Doctor addDoctor(int id, String name, String username, String password,
                            DepartmentComponent department, String specialty, WorkingSchedule schedule,
                            int slotMinutes, BigDecimal consultationFee) {
        requireAdmin();
        checkNewAccount(id, username);
        if (department == null) throw new IllegalArgumentException("Department is required.");
        Doctor doctor = (Doctor) UserFactory.DOCTOR.createUser(id, name, username, password);
        doctor.setSpecialty(specialty);
        if (schedule != null) {
            for (WorkingShift shift : schedule.getShifts()) doctor.addShift(shift);
        }
        doctor.setAppointmentDuration(slotMinutes);
        doctor.setConsultationFee(consultationFee);
        doctor.setDepartment(department);
        try {
            userRepository.save(doctor);
        } catch (RuntimeException failure) {
            doctor.setDepartment(null);
            throw failure;
        }
        if (!departments.contains(department)) departments.add(department);
        return doctor;
    }

    public void addDoctorShift(String doctorId, WorkingShift shift) {
        requireAdmin();
        Doctor doctor = findDoctorById(doctorId);
        doctor.addShift(shift);
        userRepository.update(doctor);
    }

    public void removeDoctorShift(String doctorId, WorkingShift shift) {
        requireAdmin();
        Doctor doctor = findDoctorById(doctorId);
        doctor.removeShift(shift);
        userRepository.update(doctor);
    }

    public void deactivateDoctor(String doctorId) {
        requireAdmin();
        Doctor doctor = findDoctorById(doctorId);
        doctor.deactivate();
        userRepository.update(doctor);
    }

    public void activateDoctor(String doctorId) {
        requireAdmin();
        Doctor doctor = findDoctorById(doctorId);
        doctor.activate();
        userRepository.update(doctor);
    }

    public void addDepartment(String departmentName) {
        requireAdmin();
        if (departmentName == null || departmentName.trim().isEmpty()) {
            throw new IllegalArgumentException("Department name cannot be empty.");
        }
        for (int i = 0; i < departments.size(); i++) {
            if (departments.get(i).getName().equalsIgnoreCase(departmentName.trim())) {
                throw new IllegalArgumentException("Department already exists.");
            }
        }
        departments.add(new Department(departmentName.trim()));
    }

    public List<DepartmentComponent> getDepartments() {
        return new ArrayList<>(departments);
    }

    public Doctor findDoctorById(String doctorId) {
        List<User> all = userRepository.findAll();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) instanceof Doctor && String.valueOf(all.get(i).getId()).equals(doctorId)) {
                return (Doctor) all.get(i);
            }
        }
        throw new IllegalArgumentException("Doctor not found: " + doctorId);
    }

    public List<Doctor> getActiveDoctorsByDepartment(String department) {
        List<Doctor> result = new ArrayList<>();
        for (DepartmentComponent node : departments) {
            if (node.getName().equalsIgnoreCase(department)) {
                for (Doctor d : node.getDoctors()) {
                    if (d.isActive() && !result.contains(d)) result.add(d);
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

    private void checkNewAccount(int id, String username) {
        if (username == null || username.isBlank()) throw new IllegalArgumentException("Username required.");
        for (User existing : userRepository.findAll()) {
            if (existing.getId() == id) throw new IllegalArgumentException("Duplicate user ID.");
            if (existing.getUsername().equalsIgnoreCase(username.strip()))
                throw new IllegalArgumentException("Username already exists.");
        }
    }

    private void requireAdmin() {
        if (!(currentUser instanceof Administrator)) {
            throw new SecurityException("Unauthorized: Administrator privileges required.");
        }
    }
}