package gui;

import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.stage.*;

import java.nio.file.*;
import java.util.*;

public class ActionCheck {
    static void submit(String label, boolean partial) {
        Platform.runLater(
                () -> {
                    var w =
                            Window.getWindows().stream()
                                    .filter(x -> x instanceof Stage s && s.getOwner() != null)
                                    .findFirst()
                                    .orElseThrow();
                    var root = w.getScene().getRoot();
                    if (label.equals("Complete visit")) {
                        var fields = root.lookupAll(".text-field");
                        for (var n : fields)
                            if (n instanceof TextField t
                                    && t.getParent() instanceof javafx.scene.layout.VBox parent
                                    && parent.getChildren().getFirst() instanceof Label l) {
                                String key = l.getText();
                                if (key.contains("Diagnosis")) t.setText("Demo visit");
                                if (key.equals("Dosage")
                                        || key.equals("Frequency")
                                        || key.equals("Duration")) t.setText("Demo");
                            }
                        ComboBox<?> combo = (ComboBox<?>) root.lookup(".combo-box");
                        combo.getEditor().setText("Sample C");
                        root.lookupAll(".button").stream()
                                .filter(
                                        n ->
                                                n instanceof Button b
                                                        && b.getText().equals("+ Add medicine"))
                                .map(Button.class::cast)
                                .findFirst()
                                .orElseThrow()
                                .fire();
                    }
                    if (partial) ((CheckBox) root.lookup(".check-box")).setSelected(true);
                    root.lookupAll(".button").stream()
                            .filter(n -> n instanceof Button b && b.getText().startsWith(label))
                            .map(Button.class::cast)
                            .findFirst()
                            .orElseThrow()
                            .fire();
                });
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("clinic.home", Files.createTempDirectory("action").toString());
        Platform.startup(
                () ->
                        Platform.runLater(
                                () -> {
                                    try {
                                        App app = new App();
                                        app.start(new Stage());
                                        app.demo = true;
                                        app.reload(false);
                                        services.Demo.seed(app.clinic);
                                        app.clinic.users.login("pharmacy", "demo");
                                        app.go("Prescriptions");
                                        submit("Dispense", true);
                                        new Dispensary(app)
                                                .review(
                                                        (pharmacy.model.MedicationOrder)
                                                                app.clinic
                                                                        .pharmacy
                                                                        .orders()
                                                                        .getFirst());
                                        app.reload(true);
                                        if (app.clinic.pharmacy.fills().getFirst().cost() != 47)
                                            throw new AssertionError();
                                        app.clinic.users.login("billing", "demo");
                                        app.go("Invoices");
                                        submit("Confirm payment", false);
                                        new Finance(app)
                                                .pay(
                                                        app.clinic
                                                                .billing
                                                                .getAllInvoices()
                                                                .getFirst());
                                        app.reload(true);
                                        if (app.clinic.reports.getOutstandingBalanceTotal() != 0)
                                            throw new AssertionError();
                                        app.clinic.users.login("desk", "demo");
                                        app.go("Schedule");
                                        int count = app.clinic.bookings.findAll().size();
                                        submit("Confirm booking", false);
                                        new FrontDesk(app).book(null, null);
                                        app.reload(true);
                                        if (app.clinic.bookings.findAll().size() != count + 1)
                                            throw new AssertionError();
                                        app.clinic.users.login("doctor", "demo");
                                        app.go("Consultations");
                                        var appointment = app.clinic.queue.callNextPatient("5");
                                        app.clinic.start(appointment);
                                        app.clinic.save("Called");
                                        submit("Complete visit", false);
                                        new Clinical(app).consult(appointment);
                                        app.reload(true);
                                        if (!app.clinic
                                                .patients
                                                .findPatientById(appointment.getPatientId())
                                                .getLatestVisit()
                                                .diagnosis()
                                                .equals("Demo visit")) throw new AssertionError();
                                        if (app.clinic.pharmacy.orders().size() != 2)
                                            throw new AssertionError();
                                        app.stop();
                                        System.out.println(
                                                "PASS JavaFX partial fill, full payment, slot"
                                                    + " booking and consultation via dialog buttons"
                                                    + " with reload");
                                    } catch (Throwable ex) {
                                        ex.printStackTrace();
                                        System.exit(1);
                                    } finally {
                                        Platform.exit();
                                    }
                                }));
    }
}
