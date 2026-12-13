package gui;

import appointments.Appointment;

import hospital.users.Doctor;

import javafx.scene.*;
import javafx.scene.control.*;

import pharmacy.model.MedicationOrder;
import pharmacy.model.MedicationOrder.Line;

import java.util.*;

final class Clinical extends UI {
    Clinical(App a) {
        super(a);
    }

    boolean own(Appointment a) {
        var me = c.users.getCurrentUser();
        return !(me instanceof Doctor) || a.getDoctorId().equals(id(me));
    }

    void history(Appointment a) throws Exception {
        if (!own(a)) throw new SecurityException();
        read("Medical history", c.visits.getPatientMedicalHistory(a.getPatientId()));
    }

    Node queue() {
        var me = c.users.getCurrentUser();
        var list = new ArrayList<Appointment>();
        for (var a : c.bookings.findAll())
            if (own(a)
                    && a.getStatus().equals("CHECKED_IN")
                    && c.queue.isCalled(a.getAppointmentId())) list.add(a);
        int called = list.size();
        for (var d : c.doctors())
            if (!(me instanceof Doctor) || d == me) list.addAll(c.queue.getWaitingQueue(id(d)));
        var t = table(list);
        col(t, "Token", 90, x -> c.queue.getTokenForAppointment(x.getAppointmentId()));
        col(t, "Patient", 155, x -> patient(x.getPatientId()));
        col(t, "Doctor", 130, x -> doctor(x.getDoctorId()));
        col(
                t,
                "Position",
                75,
                x -> {
                    int pos = c.queue.getQueuePosition(x.getDoctorId(), x.getAppointmentId());
                    return pos < 0 ? "—" : pos;
                });
        col(t, "Priority", 90, x -> c.queue.isUrgent(x.getAppointmentId()) ? "Urgent" : "Routine");
        col(t, "Status", 115, x -> c.queue.isCalled(x.getAppointmentId()) ? "CALLED" : "WAITING");
        var actions = bar();
        if (me instanceof Doctor)
            actions.getChildren()
                    .addAll(
                            primary(
                                    "Call next",
                                    () -> {
                                        if (called > 0)
                                            throw new IllegalStateException(
                                                    "Handle the current call first.");
                                        if (list.isEmpty())
                                            throw new IllegalStateException("Nobody is waiting.");
                                        save(
                                                "Next patient called",
                                                () -> c.queue.callNextPatient(id(me)));
                                    }),
                            btn(
                                    "Start consultation",
                                    () -> {
                                        var a = selected(t);
                                        if (!c.queue.isCalled(a.getAppointmentId()))
                                            throw new IllegalStateException(
                                                    "Select the called patient.");
                                        save(
                                                "Consultation started",
                                                () -> {
                                                    c.start(a);
                                                    app.page = "Consultations";
                                                });
                                    }),
                            btn("History", () -> history(selected(t))));
        actions.getChildren()
                .addAll(
                        btn(
                                "Requeue",
                                () -> {
                                    var a = selected(t);
                                    save(
                                            "Patient requeued",
                                            () ->
                                                    c.desk.handleNoResponse(
                                                            a.getAppointmentId(), false));
                                }),
                        danger(
                                "No-show",
                                () -> {
                                    var a = selected(t);
                                    save(
                                            "No-show recorded",
                                            () ->
                                                    c.desk.handleNoResponse(
                                                            a.getAppointmentId(), true));
                                }));
        return box(
                stats(
                        "Waiting",
                        list.size() - called,
                        "Called",
                        called,
                        "Urgent",
                        list.stream().filter(x -> c.queue.isUrgent(x.getAppointmentId())).count()),
                card(
                        actions,
                        t,
                        hint(
                                "Positions are per doctor. Select a called patient to begin,"
                                    + " requeue or record a no-show. Refresh to pick up other"
                                    + " sessions.")));
    }

    Node visits() {
        var all =
                c.bookings.findAll().stream()
                        .filter(this::own)
                        .filter(x -> x.getStatus().matches("IN_PROGRESS|COMPLETED"))
                        .toList();
        var t =
                table(
                        all.stream()
                                .sorted(
                                        Comparator.comparing(
                                                a -> !a.getStatus().equals("IN_PROGRESS")))
                                .toList());
        col(t, "Visit", 100, Appointment::getAppointmentId);
        col(t, "Time", 160, x -> stamp(x.getDateTime()));
        col(t, "Patient", 170, x -> patient(x.getPatientId()));
        col(t, "Status", 140, Appointment::getStatus);
        return card(
                bar(
                        search(t, "Find patient", x -> patient(x.getPatientId())),
                        primary("Open consultation", () -> consult(selected(t))),
                        btn("Medical history", () -> history(selected(t)))),
                t,
                hint(
                        "Start a consultation from the waiting room. Completed visits remain in the"
                            + " patient’s history."));
    }

    void consult(Appointment a) throws Exception {
        if (!a.getStatus().equals("IN_PROGRESS")) {
            history(a);
            return;
        }
        var vitals = text("");
        var symptoms = text("");
        var diagnosis = text("");
        var tests = text("");
        var notes = new TextArea();
        notes.setPrefRowCount(2);
        var lines = new ListView<Line>();
        lines.setPrefHeight(85);
        var med = choices(c.pharmacy.catalog().stream().sorted().toList(), s -> s);
        med.setEditable(true);
        med.setConverter(new javafx.util.converter.DefaultStringConverter());
        med.setValue(null);
        var qty = text("1");
        var dose = text("");
        var frequency = text("");
        var duration = text("");
        var instructions = text("");
        var add =
                btn(
                        "+ Add medicine",
                        () -> {
                            var line =
                                    new Line(
                                            med.getEditor().getText(),
                                            integer(qty),
                                            dose.getText(),
                                            frequency.getText(),
                                            duration.getText(),
                                            instructions.getText());
                            lines.getItems().add(line);
                            med.setValue(null);
                            med.getSelectionModel().clearSelection();
                            med.getEditor().clear();
                            qty.setText("1");
                            dose.clear();
                            duration.clear();
                            frequency.clear();
                            instructions.clear();
                        });
        var content =
                box(
                        row(
                                hint(stamp(a.getDateTime())),
                                space(),
                                btn("Previous visits", () -> history(a))),
                        row(field("Symptoms", symptoms), field("Vital signs", vitals)),
                        row(
                                field("Diagnosis • required", diagnosis),
                                field("Requested tests", tests)),
                        field("Clinical notes", notes),
                        title("Prescription"),
                        row(field("Medicine • select or type", med), field("Units", qty)),
                        row(
                                field("Dosage", dose),
                                field("Frequency", frequency),
                                field("Duration", duration)),
                        field("Instructions", instructions),
                        bar(
                                add,
                                btn(
                                        "Remove line",
                                        () ->
                                                lines.getItems()
                                                        .remove(
                                                                need(
                                                                        lines.getSelectionModel()
                                                                                .getSelectedItem())))),
                        lines);
        form(
                patient(a.getPatientId()),
                content,
                "Complete visit",
                "Consultation completed",
                () -> {
                    if (!med.getEditor().getText().isBlank()
                            || !dose.getText().isBlank()
                            || !frequency.getText().isBlank()
                            || !duration.getText().isBlank()
                            || !instructions.getText().isBlank())
                        throw new IllegalArgumentException(
                                "Add the medicine to the list or clear its fields first.");
                    if (diagnosis.getText().isBlank())
                        throw new IllegalArgumentException("Enter the diagnosis.");
                },
                () -> {
                    var rx =
                            lines.getItems().isEmpty()
                                    ? null
                                    : new MedicationOrder(a, lines.getItems());
                    c.visits.completeConsultation(
                            a.getAppointmentId(),
                            vitals.getText(),
                            symptoms.getText(),
                            diagnosis.getText(),
                            notes.getText(),
                            tests.getText().isBlank() ? List.of() : List.of(tests.getText()),
                            rx);
                });
    }
}
