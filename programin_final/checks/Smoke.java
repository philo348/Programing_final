package gui;

import javafx.application.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.stage.*;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;

import javax.imageio.ImageIO;

public class Smoke {
    static boolean failed;

    static void capture(Scene scene, String key) throws Exception {
        var snap = scene.snapshot(null);
        int w = (int) snap.getWidth(), h = (int) snap.getHeight();
        var image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        int[] pixels = new int[w * h];
        snap.getPixelReader()
                .getPixels(
                        0,
                        0,
                        w,
                        h,
                        javafx.scene.image.PixelFormat.getIntArgbInstance(),
                        pixels,
                        0,
                        w);
        image.setRGB(0, 0, w, h, pixels, 0, w);
        ImageIO.write(
                image, "png", Path.of(System.getProperty("shots", "."), key + ".png").toFile());
        System.out.println("PASS " + key);
    }

    static void dialog(String name, Runnable action) {
        Platform.runLater(
                () -> {
                    var window =
                            Window.getWindows().stream()
                                    .filter(w -> w instanceof Stage s && s.getOwner() != null)
                                    .findFirst()
                                    .orElseThrow();
                    try {
                        capture(window.getScene(), name);
                    } catch (Exception ex) {
                        failed = true;
                        ex.printStackTrace();
                    }
                    window.hide();
                });
        action.run();
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("clinic.home", Files.createTempDirectory("harbor-test").toString());
        Platform.startup(
                () ->
                        Platform.runLater(
                                () -> {
                                    try {
                                        App app = new App();
                                        Stage stage = new Stage();
                                        app.start(stage);
                                        capture(stage.getScene(), "Setup");
                                        app.demo = true;
                                        app.reload(false);
                                        services.Demo.seed(app.clinic);
                                        app.login();
                                        capture(stage.getScene(), "Demo");
                                        for (String user :
                                                List.of(
                                                        "admin",
                                                        "desk",
                                                        "doctor",
                                                        "pharmacy",
                                                        "billing")) {
                                            app.clinic.users.login(user, "demo");
                                            for (String route : app.routes()) {
                                                app.go(route);
                                                capture(
                                                        stage.getScene(),
                                                        user + "-" + route.replace(" ", ""));
                                            }
                                            switch (user) {
                                                case "admin" ->
                                                        dialog(
                                                                "StaffForm",
                                                                () -> new Admin(app).edit(null));
                                                case "desk" ->
                                                        dialog(
                                                                "Book",
                                                                () ->
                                                                        new FrontDesk(app)
                                                                                .book(null, null));
                                                case "doctor" -> {
                                                    var a = app.clinic.queue.callNextPatient("5");
                                                    app.clinic.start(a);
                                                    dialog(
                                                            "Consult",
                                                            () ->
                                                                    UI.run(
                                                                            () ->
                                                                                    new Clinical(
                                                                                                    app)
                                                                                            .consult(
                                                                                                    a)));
                                                }
                                                case "pharmacy" ->
                                                        dialog(
                                                                "Fill",
                                                                () ->
                                                                        new Dispensary(app)
                                                                                .review(
                                                                                        (pharmacy
                                                                                                        .model
                                                                                                        .MedicationOrder)
                                                                                                app.clinic
                                                                                                        .pharmacy
                                                                                                        .orders()
                                                                                                        .getFirst()));
                                                case "billing" ->
                                                        dialog(
                                                                "CreateInvoice",
                                                                () ->
                                                                        new Finance(app)
                                                                                .create(null));
                                            }
                                        }
                                        app.stop();
                                    } catch (Throwable t) {
                                        t.printStackTrace();
                                        failed = true;
                                    } finally {
                                        Platform.exit();
                                    }
                                }));
    }
}
