package gui;

import hospital.departments.*;
import hospital.schedules.*;
import hospital.users.*;

import javafx.scene.*;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

final class Admin extends UI {
    Admin(App a) {
        super(a);
    }

    Node staff() {
        var t = table(c.accounts.findAll());
        col(t, "ID", 60, User::getId);
        col(t, "Name", 180, User::getName);
        col(t, "Username", 130, User::getUsername);
        col(t, "Role", 145, x -> nice(UserFactory.roleOf(x)));
        col(t, "Department", 145, x -> x instanceof Doctor d ? d.getDepartment().getName() : "—");
        col(t, "Status", 110, x -> x instanceof Doctor d && !d.isActive() ? "INACTIVE" : "ACTIVE");
        return card(
                bar(
                        search(t, "Name or username", u -> u.getName() + " " + u.getUsername()),
                        primary("+ Add staff", () -> edit(null)),
                        btn("Edit", () -> edit(selected(t))),
                        danger(
                                "Toggle doctor access",
                                () -> {
                                    if (!(selected(t) instanceof Doctor d))
                                        throw new IllegalArgumentException("Select a doctor.");
                                    save(
                                            d.isActive()
                                                    ? "Doctor deactivated"
                                                    : "Doctor activated",
                                            () -> {
                                                if (d.isActive()) c.users.deactivateDoctor(id(d));
                                                else c.users.activateDoctor(id(d));
                                            });
                                })),
                t,
                hint(
                        "New doctors start inactive. Add a shift in Working hours, then activate"
                            + " the account here."));
    }

    void edit(User u) {
        Doctor d = u instanceof Doctor doc ? doc : null;
        var role = choices(List.of(UserFactory.values()), UI::nice);
        if (u != null) {
            role.setValue(UserFactory.roleOf(u));
            role.setDisable(true);
        }
        var number = text(u == null ? "" : id(u));
        number.setDisable(u != null);
        var name = text(u == null ? "" : u.getName());
        var username = text(u == null ? "" : u.getUsername());
        var password = new PasswordField();
        var department = choices(c.users.getDepartments(), DepartmentComponent::getName);
        if (d != null) department.setValue(d.getDepartment());
        var specialty = text(d == null ? "" : d.getSpecialty());
        var minutes = text(d == null ? "30" : "" + d.getAppointmentDuration());
        var fee = text(d == null ? "0" : d.getConsultationFee().toPlainString());
        var medical =
                box(
                        row(field("Department", department), field("Specialty", specialty)),
                        row(
                                field("Visit duration • minutes", minutes),
                                field("Consultation • EGP", fee)));
        medical.visibleProperty().bind(role.valueProperty().isEqualTo(UserFactory.DOCTOR));
        medical.managedProperty().bind(medical.visibleProperty());
        form(
                u == null ? "Register staff" : "Edit account",
                box(
                        row(field("ID", number), field("Role", role)),
                        field("Full name", name),
                        field("Username", username),
                        field(
                                u == null ? "Password" : "New password • leave blank to keep",
                                password),
                        medical),
                "Save account",
                "Staff account saved",
                () -> {
                    if (role.getValue() == UserFactory.DOCTOR) {
                        var price = BigDecimal.valueOf(amount(fee));
                        int duration = integer(minutes);
                        if (duration < 1 || duration > 1440)
                            throw new IllegalArgumentException(
                                    "Enter a duration between 1 and 1440 minutes.");
                        if (d == null)
                            c.users.addDoctor(
                                    integer(number),
                                    name.getText(),
                                    username.getText(),
                                    password.getText(),
                                    need(department.getValue()),
                                    specialty.getText(),
                                    null,
                                    duration,
                                    price);
                        else {
                            if (duration != d.getAppointmentDuration()
                                    && c.appointments.getAppointmentsForDoctor(id(d)).stream()
                                            .anyMatch(
                                                    x ->
                                                            x.getStatus()
                                                                    .matches(
                                                                            "BOOKED|CHECKED_IN|IN_PROGRESS")))
                                throw new IllegalStateException(
                                        "Resolve open appointments before changing slot length.");
                            d.setSpecialty(specialty.getText());
                            d.setConsultationFee(price);
                            d.setAppointmentDuration(duration);
                            d.setDepartment(need(department.getValue()));
                        }
                    } else if (u == null)
                        c.users.registerUser(
                                role.getValue().name(),
                                integer(number),
                                name.getText(),
                                username.getText(),
                                password.getText());
                    if (u != null)
                        c.users.edit(u, name.getText(), username.getText(), password.getText());
                });
    }

    Node departments() {
        var all = c.users.getDepartments();
        var parents =
                all.stream()
                        .filter(Department.class::isInstance)
                        .map(Department.class::cast)
                        .toList();
        var t = table(all);
        col(t, "Name", 180, DepartmentComponent::getName);
        col(t, "Type", 120, x -> x instanceof Department ? "Department" : "Specialty");
        col(
                t,
                "Parents",
                180,
                x ->
                        String.join(
                                ", ",
                                parents.stream()
                                        .filter(p -> p.getSubDepartments().contains(x))
                                        .map(Department::getName)
                                        .toList()));
        col(t, "Direct", 80, x -> x.getDirectDoctors().size());
        col(
                t,
                "Eligible doctors",
                200,
                x ->
                        String.join(
                                ", ",
                                c.users.getActiveDoctorsByDepartment(x.getName()).stream()
                                        .map(User::getName)
                                        .toList()));
        var parent = choices(parents, Department::getName);
        var child = choices(all, DepartmentComponent::getName);
        return box(
                card(
                        bar(
                                primary(
                                        "+ Department",
                                        () -> {
                                            var n = text("");
                                            form(
                                                    "New department",
                                                    field("Name", n),
                                                    "Create",
                                                    "Department added",
                                                    () -> c.users.addDepartment(n.getText()));
                                        }),
                                btn(
                                        "+ Specialty",
                                        () -> {
                                            var n = text("");
                                            var p = choices(parents, Department::getName);
                                            form(
                                                    "New specialty",
                                                    box(field("Parent", p), field("Name", n)),
                                                    "Create",
                                                    "Specialty added",
                                                    () ->
                                                            c.users.addSpecialty(
                                                                    p.getValue(), n.getText()));
                                        })),
                        t),
                card(
                        title("Department links"),
                        hint(
                                "A specialty can belong to several departments. Eligible doctors"
                                    + " include active doctors in child departments."),
                        bar(
                                parent,
                                child,
                                btn(
                                        "Link",
                                        () ->
                                                save(
                                                        "Linked",
                                                        () ->
                                                                parent.getValue()
                                                                        .addSubDepartment(
                                                                                child.getValue()))),
                                danger(
                                        "Unlink",
                                        () ->
                                                save(
                                                        "Unlinked",
                                                        () ->
                                                                parent.getValue()
                                                                        .removeSubDepartment(
                                                                                child
                                                                                        .getValue()))))));
    }

    record Shift(Doctor doctor, WorkingShift time) {}

    Node hours() {
        var t =
                table(
                        c.doctors().stream()
                                .flatMap(d -> d.getShifts().stream().map(s -> new Shift(d, s)))
                                .toList());
        col(t, "Doctor", 170, x -> x.doctor.getName());
        col(t, "Day", 130, x -> nice(x.time.day()));
        col(t, "Start", 80, x -> x.time.startTime());
        col(t, "End", 80, x -> x.time.endTime());
        col(t, "Minutes", 75, x -> x.doctor.getAppointmentDuration());
        col(t, "Fee • EGP", 90, x -> x.doctor.getConsultationFee());
        var doc = choices(c.doctors(), x -> x.getName() + " • " + id(x));
        var day = choices(List.of(DayOfWeek.values()), UI::nice);
        var start = text("09:00");
        var end = text("17:00");
        return box(
                card(
                        title("Weekly shift"),
                        row(
                                field("Doctor", doc),
                                field("Weekday", day),
                                field("Start • HH:mm", start),
                                field("End • HH:mm", end)),
                        bar(
                                primary(
                                        "+ Add shift",
                                        () ->
                                                save(
                                                        "Shift saved",
                                                        () -> {
                                                            Doctor d = need(doc.getValue());
                                                            var shift =
                                                                    new WorkingShift(
                                                                            day.getValue(),
                                                                            LocalTime.parse(
                                                                                    start
                                                                                            .getText()),
                                                                            LocalTime.parse(
                                                                                    end.getText()));
                                                            if (Duration.between(
                                                                                    shift
                                                                                            .startTime(),
                                                                                    shift.endTime())
                                                                            .toMinutes()
                                                                    < d.getAppointmentDuration())
                                                                throw new IllegalArgumentException(
                                                                        "Shift is shorter than one"
                                                                            + " appointment.");
                                                            c.users.addDoctorShift(id(d), shift);
                                                        })),
                                danger(
                                        "Remove selected shift",
                                        () -> {
                                            var x = selected(t);
                                            if (x.doctor.isActive()
                                                    && x.doctor.getShifts().size() == 1)
                                                throw new IllegalStateException(
                                                        "Deactivate this doctor before removing the"
                                                            + " final shift.");
                                            for (var a :
                                                    c.appointments.getAppointmentsForDoctor(
                                                            id(x.doctor)))
                                                if (a.getStatus()
                                                                .matches(
                                                                        "BOOKED|CHECKED_IN|IN_PROGRESS")
                                                        && a.getDateTime().getDayOfWeek()
                                                                == x.time.day()
                                                        && x.time.contains(
                                                                a.getDateTime().toLocalTime(),
                                                                a.getEndTime().toLocalTime()))
                                                    throw new IllegalStateException(
                                                            "Resolve appointments in this shift"
                                                                + " first.");
                                            save(
                                                    "Shift removed",
                                                    () ->
                                                            c.users.removeDoctorShift(
                                                                    id(x.doctor), x.time));
                                        }))),
                card(search(t, "Find doctor", x -> x.doctor.getName()), t));
    }
}
