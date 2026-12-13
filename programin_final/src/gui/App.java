package gui;

import static gui.UI.*;

import hospital.storage.Clinic;
import hospital.users.*;

import javafx.application.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class App extends Application {
    static final String CSS = App.class.getResource("clinic.css").toExternalForm();
    Clinic clinic;
    Stage stage;
    boolean demo;
    String page;
    LocalDate day = LocalDate.now();
    boolean weekly;
    private final Path home =
            Path.of(
                    System.getProperty(
                            "clinic.home",
                            Path.of(System.getProperty("user.home"), ".harbor-clinic").toString()));

    private Path folder() {
        return home.resolve(demo ? "demo" : "main");
    }

    public void start(Stage stage) {
        this.stage = stage;
        stage.setTitle("Harbor  /  Hospital management");
        var scene = new Scene(new StackPane(), 1210, 775);
        scene.getStylesheets().add(CSS);
        stage.setScene(scene);
        stage.setMinWidth(980);
        stage.setMinHeight(640);
        try {
            reload(false);
            login();
            stage.show();
        } catch (Exception ex) {
            stage.getScene()
                    .setRoot(
                            new StackPane(
                                    card(
                                            title("Cannot open the main workspace"),
                                            hint(ex.getMessage()),
                                            btn(
                                                    "Retry",
                                                    () -> {
                                                        reload(false);
                                                        login();
                                                    }))));
            stage.show();
        }
    }

    public void stop() throws Exception {
        if (clinic != null) clinic.close();
    }

    void reload(boolean keep) throws Exception {
        var next = Clinic.open(folder());
        if (clinic != null) {
            if (keep) next.users.resume(clinic.users);
            clinic.close();
        }
        clinic = next;
    }

    void commit(String message, Action action) throws Exception {
        try {
            action.run();
            clinic.save(message);
        } catch (Exception ex) {
            try {
                reload(true);
                render("");
            } catch (Exception failed) {
                stage.getScene()
                        .setRoot(
                                new StackPane(
                                        card(
                                                title("Workspace unavailable"),
                                                hint(
                                                        "Check access to the data folder, then"
                                                            + " retry opening your last saved"
                                                            + " session."),
                                                btn(
                                                        "Reopen",
                                                        () -> {
                                                            reload(false);
                                                            login();
                                                        }))));
                throw failed;
            }
            throw ex;
        }
        render(message);
    }

    HBox brand() {
        SVGPath symbol = new SVGPath();
        symbol.setContent("M11 0H21V11H32V21H21V32H11V21H0V11H11Z");
        symbol.setFill(javafx.scene.paint.Color.web("#5de1c4"));
        return row(symbol, label("Harbor", "brand"));
    }

    void login() {
        page = null;
        boolean fresh = clinic.accounts.findAll().isEmpty();
        var user = text("");
        var pass = new PasswordField();
        var name = text("");
        var panel =
                box(
                        label(fresh ? "Set up your clinic" : "Welcome back", "pageTitle"),
                        hint(
                                fresh
                                        ? "Create the first administrator account."
                                        : demo
                                                ? "Demo workspace   •   Password for all roles is"
                                                      + " demo"
                                                : "Sign in with your staff account."));
        if (fresh) panel.getChildren().add(field("Administrator name", name));
        panel.getChildren().addAll(field("Username", user), field("Password", pass));
        var enter =
                primary(
                        fresh ? "Create administrator" : "Sign in",
                        () -> {
                            if (user.getText().isBlank()
                                    || pass.getText().isBlank()
                                    || (fresh && name.getText().isBlank()))
                                throw new IllegalArgumentException("Complete all sign-in fields.");
                            if (fresh) {
                                clinic.initialize(name.getText(), user.getText(), pass.getText());
                                try {
                                    clinic.save("Administrator created");
                                } catch (Exception ex) {
                                    reload(false);
                                    login();
                                    throw ex;
                                }
                            } else reload(false);
                            clinic.users.login(user.getText().strip(), pass.getText());
                            page = routes().getFirst();
                            day = LocalDate.now();
                            weekly = false;
                            render("");
                        });
        enter.setDefaultButton(true);
        enter.setMaxWidth(Double.MAX_VALUE);
        panel.getChildren().add(enter);
        if (demo) {
            var roles = bar();
            for (String role : List.of("admin", "desk", "doctor", "pharmacy", "billing"))
                roles.getChildren()
                        .add(
                                btn(
                                        role,
                                        () -> {
                                            user.setText(role);
                                            pass.setText("demo");
                                            enter.fire();
                                        }));
            panel.getChildren().addAll(hint("Sign in as"), roles);
        }
        var change =
                btn(
                        demo ? "Return to main workspace" : "Explore the demo clinic",
                        () -> {
                            boolean before = demo;
                            demo = !demo;
                            try {
                                reload(false);
                                if (demo && clinic.accounts.findAll().isEmpty())
                                    services.Demo.seed(clinic);
                                login();
                            } catch (Exception ex) {
                                demo = before;
                                reload(false);
                                login();
                                throw ex;
                            }
                        });
        change.setMaxWidth(Double.MAX_VALUE);
        panel.getChildren().addAll(new Separator(), change);
        panel.setMaxSize(380, Region.USE_PREF_SIZE);
        panel.setSpacing(17);
        var sidebar =
                style(box(brand(), label("Hospital management", "light"), new Skyline()), "rail");
        sidebar.setPrefWidth(395);
        sidebar.setAlignment(Pos.CENTER);
        var right = grow(new StackPane(panel));
        stage.getScene().setRoot(new HBox(sidebar, right));
    }

    List<String> routes() {
        return switch (UserFactory.roleOf(clinic.users.getCurrentUser())) {
            case ADMINISTRATOR ->
                    List.of(
                            "Overview",
                            "Staff",
                            "Departments",
                            "Working hours",
                            "Schedule",
                            "Reports");
            case RECEPTIONIST -> List.of("Patients", "Schedule", "Waiting room");
            case DOCTOR -> List.of("Waiting room", "Schedule", "Consultations");
            case PHARMACIST -> List.of("Prescriptions", "Inventory", "Dispensing log");
            case ACCOUNTANT -> List.of("Invoices", "Unbilled charges", "Payments", "Revenue");
        };
    }

    void go(String name) {
        page = name;
        render("");
    }

    void render(String message) {
        var me = clinic.users.getCurrentUser();
        if (me == null) {
            login();
            return;
        }
        if (!routes().contains(page)) page = routes().getFirst();
        var rail =
                style(box(brand(), label(demo ? "DEMO CLINIC" : "WORKSPACE", "railLabel")), "rail");
        rail.setPrefWidth(218);
        rail.setMinWidth(208);
        rail.setSpacing(6);
        int i = 1;
        for (var name : routes()) {
            var link = style(btn("0" + i++ + "     " + name, () -> go(name)), "nav");
            if (page.equals(name)) style(link, "current");
            link.setMaxWidth(Double.MAX_VALUE);
            rail.getChildren().add(link);
        }
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        rail.getChildren()
                .addAll(
                        spacer,
                        label(me.getName(), "staff"),
                        label(nice(UserFactory.roleOf(me)), "light"),
                        style(
                                btn(
                                        "Sign out",
                                        () -> {
                                            clinic.users.logout();
                                            login();
                                        }),
                                "nav"));
        var header =
                row(
                        label(page, "pageTitle"),
                        space(),
                        hint(
                                LocalDate.now()
                                        .format(
                                                DateTimeFormatter.ofPattern(
                                                        "EEEE, d MMM yyyy", Locale.ENGLISH))),
                        btn(
                                "Refresh",
                                () -> {
                                    reload(true);
                                    render("Updated");
                                }));
        Node body =
                switch (page) {
                    case "Overview" -> new Reports(this).overview();
                    case "Reports", "Revenue" -> new Reports(this).reports();
                    case "Staff" -> new Admin(this).staff();
                    case "Departments" -> new Admin(this).departments();
                    case "Working hours" -> new Admin(this).hours();
                    case "Patients" -> new FrontDesk(this).patients();
                    case "Schedule" -> new FrontDesk(this).schedule();
                    case "Waiting room" -> new Clinical(this).queue();
                    case "Consultations" -> new Clinical(this).visits();
                    case "Prescriptions" -> new Dispensary(this).orders();
                    case "Inventory" -> new Dispensary(this).stock();
                    case "Dispensing log" -> new Dispensary(this).log();
                    case "Invoices" -> new Finance(this).invoices();
                    case "Unbilled charges" -> new Finance(this).charges();
                    case "Payments" -> new Finance(this).payments();
                    default -> throw new IllegalArgumentException();
                };
        var main = box(header);
        main.setSpacing(20);
        main.setPadding(new Insets(28, 30, 32, 30));
        if (!message.isEmpty()) main.getChildren().add(label("✓   " + message, "badge"));
        main.getChildren().add(body);
        var root = new BorderPane(scroll(main));
        root.setLeft(rail);
        stage.getScene().setRoot(root);
    }
}
