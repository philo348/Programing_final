package gui;

import appointments.Appointment;

import hospital.departments.DepartmentComponent;
import hospital.patients.*;
import hospital.users.*;

import javafx.scene.*;
import javafx.scene.control.*;

import java.time.*;
import java.util.*;

final class FrontDesk extends UI {
    FrontDesk(App a) {
        super(a);
    }

    Node patients() {
        var t = table(c.patients.searchPatients(""));
        col(t, "Patient", 165, p -> p.getDetails().name());
        col(t, "Phone", 126, p -> p.getDetails().phone());
        col(t, "Born", 110, p -> p.getDetails().dateOfBirth());
        col(t, "Address", 145, p -> p.getDetails().address());
        col(t, "Patient ID", 200, UI::pid);
        return box(
                stats(
                        "Registered",
                        t.getItems().size(),
                        "Scheduled today",
                        c.dashboard.getTodaysAppointmentsCount(),
                        "Awaiting check-in",
                        c.dashboard.getAwaitingCheckInCount(),
                        "Waiting",
                        c.dashboard.getTotalWaitingQueueCount()),
                card(
                        bar(
                                search(t, "Name, phone or patient ID", p -> person(p) + pid(p)),
                                primary("+ Register", () -> edit(null)),
                                btn("Edit", () -> edit(selected(t))),
                                btn(
                                        "Patient file",
                                        () -> {
                                            var p = selected(t);
                                            var d = p.getDetails();
                                            view(
                                                    d.name(),
                                                    box(
                                                            hint(pid(p)),
                                                            title(d.phone()),
                                                            hint(
                                                                    d.address()
                                                                            + "  •  "
                                                                            + d.dateOfBirth()),
                                                            hint(
                                                                    "Emergency contact   "
                                                                            + d.emergencyContact()),
                                                            title("Appointments"),
                                                            appointments(
                                                                    c.bookings.findAll().stream()
                                                                            .filter(
                                                                                    a ->
                                                                                            a.getPatientId()
                                                                                                    .equals(
                                                                                                            pid(
                                                                                                                    p)))
                                                                            .toList())));
                                        }),
                                btn("Book visit", () -> book(selected(t), null))),
                        t,
                        hint(
                                "Select a patient to view appointments, edit details or book a"
                                    + " visit. Hover over a shortened ID to see it in full.")));
    }

    void edit(Patient p) {
        var d = p == null ? null : p.getDetails();
        var name = text(d == null ? "" : d.name());
        var phone = text(d == null ? "" : d.phone());
        var address = text(d == null ? "" : d.address());
        var dob = date(d == null ? null : d.dateOfBirth());
        dob.setEditable(true);
        var contact = text(d == null ? "" : d.emergencyContact());
        form(
                p == null ? "Register patient" : "Edit patient",
                box(
                        field("Full name", name),
                        row(field("Phone • 11 digits", phone), field("Date of birth", dob)),
                        field("Address", address),
                        field("Emergency contact", contact)),
                "Save patient",
                "Patient saved",
                () -> {
                    dob.commitValue();
                    new PatientDetails(
                            name.getText(),
                            phone.getText(),
                            address.getText(),
                            dob.getValue(),
                            contact.getText());
                    if (!phone.getText().strip().matches("[0-9]{11}"))
                        throw new IllegalArgumentException("Enter an 11-digit phone number.");
                },
                () -> {
                    if (p == null)
                        c.desk.registerPatient(
                                name.getText(),
                                phone.getText(),
                                address.getText(),
                                dob.getValue(),
                                contact.getText());
                    else
                        c.desk.updatePatientDetails(
                                pid(p),
                                name.getText(),
                                phone.getText(),
                                address.getText(),
                                dob.getValue(),
                                contact.getText());
                });
    }

    TableView<Appointment> appointments(List<Appointment> list) {
        var t =
                table(
                        list.stream()
                                .sorted(Comparator.comparing(Appointment::getDateTime))
                                .toList());
        col(t, "Date & time", 155, a -> a.getDateTime().toString().replace('T', ' '));
        col(t, "Patient", 140, a -> patient(a.getPatientId()));
        col(t, "Doctor", 125, a -> doctor(a.getDoctorId()));
        col(t, "Department", 125, Appointment::getDepartmentId);
        col(t, "Token", 80, a -> c.queue.getTokenForAppointment(a.getAppointmentId()));
        col(t, "Status", 130, Appointment::getStatus);
        return t;
    }

    Node schedule() {
        var me = c.users.getCurrentUser();
        var date = date(app.day);
        var range = options("Day", "7 days");
        range.getSelectionModel().select(app.weekly ? 1 : 0);
        var t =
                appointments(
                        c.bookings.findAll().stream()
                                .filter(
                                        a -> {
                                            LocalDate d = a.getDateTime().toLocalDate();
                                            return (!(me instanceof Doctor)
                                                            || a.getDoctorId().equals(id(me)))
                                                    && !d.isBefore(app.day)
                                                    && d.isBefore(
                                                            app.day.plusDays(app.weekly ? 7 : 1));
                                        })
                                .toList());
        var top =
                bar(
                        date,
                        range,
                        btn(
                                "Show",
                                () -> {
                                    app.day = need(date.getValue());
                                    app.weekly = range.getValue().equals("7 days");
                                    app.render("");
                                }),
                        btn(
                                "Today",
                                () -> {
                                    app.day = LocalDate.now();
                                    app.render("");
                                }),
                        search(
                                t,
                                "Doctor, patient, department or status",
                                a ->
                                        doctor(a.getDoctorId())
                                                + patient(a.getPatientId())
                                                + a.getDepartmentId()
                                                + a.getStatus()
                                                + a.getAppointmentId()));
        var result = card(top, t);
        if (me instanceof Receptionist)
            result.getChildren()
                    .addAll(
                            bar(
                                    primary("+ Book", () -> book(null, null)),
                                    btn("Reschedule", () -> book(null, selected(t))),
                                    btn("Check in", () -> checkIn(selected(t))),
                                    danger(
                                            "Cancel visit",
                                            () -> {
                                                var a = selected(t);
                                                save(
                                                        "Visit cancelled",
                                                        () ->
                                                                c.desk.cancelAppointment(
                                                                        a.getAppointmentId()));
                                            }),
                                    danger(
                                            "No-show",
                                            () -> {
                                                var a = selected(t);
                                                save(
                                                        "No-show recorded",
                                                        () ->
                                                                c.desk.handleNoResponse(
                                                                        a.getAppointmentId(),
                                                                        true));
                                            })));
        if (me instanceof Doctor)
            result.getChildren()
                    .add(btn("Medical history", () -> new Clinical(app).history(selected(t))));
        return result;
    }

    void checkIn(Appointment a) {
        if (!a.getDateTime().toLocalDate().equals(LocalDate.now()))
            throw new IllegalArgumentException("Check in on the appointment date.");
        var urgent = new CheckBox("Urgent • ahead of routine arrivals");
        form(
                "Check in " + patient(a.getPatientId()),
                box(hint(stamp(a.getDateTime()) + "   •   " + doctor(a.getDoctorId())), urgent),
                "Check in",
                "Checked in • token shown in schedule",
                () -> c.desk.checkInPatient(a.getAppointmentId(), urgent.isSelected()));
    }

    void book(Patient patient, Appointment old) {
        var person = choices(c.patients.searchPatients(""), UI::person);
        if (old != null) patient = c.patients.findPatientById(old.getPatientId());
        if (patient != null) {
            person.setValue(patient);
            person.setDisable(true);
        }
        var day = date(old == null ? app.day : old.getDateTime().toLocalDate());
        var mode = options("Specific doctor", "Any eligible doctor");
        var doc =
                choices(
                        c.doctors().stream().filter(Doctor::isActive).toList(),
                        d -> d.getName() + " • " + d.getSpecialty() + " • " + id(d));
        var dept = choices(c.users.getDepartments(), DepartmentComponent::getName);
        if (old != null) {
            mode.setDisable(true);
            doc.setValue(c.users.findDoctorById(old.getDoctorId()));
            doc.setDisable(true);
        }
        var slots = choices(List.<LocalDateTime>of(), x -> x.toLocalTime().toString());
        slots.setPromptText("No available slots");
        Runnable update =
                () -> {
                    boolean any = mode.getSelectionModel().getSelectedIndex() == 1;
                    dept.setDisable(!any);
                    doc.setDisable(any || old != null);
                    var set = new TreeSet<LocalDateTime>();
                    var docs =
                            any
                                    ? c.users.getActiveDoctorsByDepartment(
                                            dept.getValue().getName())
                                    : doc.getValue() == null
                                            ? List.<Doctor>of()
                                            : List.of(doc.getValue());
                    if (day.getValue() != null && !day.getValue().isBefore(LocalDate.now()))
                        for (var d : docs)
                            for (var s : c.desk.getAvailableSlots(id(d), day.getValue()))
                                set.add(s.startTime());
                    slots.setValue(null);
                    slots.getItems().setAll(set);
                    slots.getSelectionModel().selectFirst();
                };
        mode.setOnAction(e -> update.run());
        dept.setOnAction(e -> update.run());
        doc.setOnAction(e -> update.run());
        day.setOnAction(e -> update.run());
        update.run();
        form(
                old == null ? "Book appointment" : "Reschedule",
                box(
                        field("Patient", person),
                        field("Book with", mode),
                        field("Doctor", doc),
                        field("Department • includes specialties", dept),
                        row(field("Date", day), field("Available start time", slots))),
                "Confirm booking",
                "Schedule updated",
                () -> {
                    need(person.getValue());
                    if (slots.getValue() == null)
                        throw new IllegalArgumentException(
                                "Choose an available slot. Check the doctor's hours and the date.");
                },
                () -> {
                    var when = need(slots.getValue());
                    String p = pid(need(person.getValue()));
                    if (old != null) c.desk.rescheduleAppointment(old.getAppointmentId(), when);
                    else if (dept.isDisabled())
                        c.desk.bookAppointment(p, id(need(doc.getValue())), when);
                    else c.desk.bookAppointmentByDepartment(p, dept.getValue().getName(), when);
                    app.day = when.toLocalDate();
                    app.page = "Schedule";
                });
    }
}
