package hospital.storage;

import hospital.departments.DepartmentComponent;
import hospital.schedules.WorkingShift;
import hospital.users.Doctor;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class DoctorFile {
    private DoctorFile() {}

    static String filename(int id) { return "doctors/" + id + ".properties"; }

    static byte[] save(Doctor doctor, Map<UUID, DepartmentComponent> departments) throws IOException {
        Fields f = new Fields();
        DepartmentComponent department = doctor.getDepartment();
        if (department != null && departments.get(department.getId()) != department)
            throw new IOException("Missing department for doctor " + doctor.getId());
        f.put("id", doctor.getId());
        f.put("department", department == null ? "" : department.getId());
        f.put("specialty", Objects.toString(doctor.getSpecialty(), ""));
        f.put("fee", doctor.getConsultationFee());
        f.put("minutes", doctor.getAppointmentDuration());
        f.put("active", doctor.isActive());
        List<WorkingShift> shifts = doctor.getShifts();
        f.put("shifts", shifts.size());
        int index = 0;
        for (WorkingShift shift : shifts)
            f.put("shift." + index++, shift.day() + "," + shift.startTime() + "," + shift.endTime());
        return f.bytes();
    }

    // Restore into the same Doctor instance created by UserFile.
    static void load(Fields f, Doctor doctor, Map<UUID, DepartmentComponent> departments)
            throws IOException {
        if (f.number("id") != doctor.getId()) throw new IOException("Mismatched doctor ID");
        String specialty = f.get("specialty");
        if (!specialty.isEmpty()) doctor.setSpecialty(specialty);
        doctor.setConsultationFee(new BigDecimal(f.get("fee")));
        int minutes = f.count("minutes");
        if (minutes > 0) doctor.setAppointmentDuration(minutes);
        String departmentId = f.get("department");
        if (!departmentId.isEmpty()) {
            DepartmentComponent department = departments.get(UUID.fromString(departmentId));
            if (department == null) throw new IOException("Unknown department " + departmentId);
            doctor.setDepartment(department);
        }
        int count = f.count("shifts");
        for (int i = 0; i < count; i++) {
            String[] parts = f.get("shift." + i).split(",", -1);
            if (parts.length != 3) throw new IOException("Malformed working shift");
            doctor.addShift(new WorkingShift(DayOfWeek.valueOf(parts[0]),
                    LocalTime.parse(parts[1]), LocalTime.parse(parts[2])));
        }
        if (f.flag("active")) doctor.activate();
        else doctor.deactivate();
    }
}
