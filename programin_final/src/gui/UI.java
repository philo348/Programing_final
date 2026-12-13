package gui;

import hospital.patients.Patient;
import hospital.storage.Clinic;
import hospital.users.*;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;

class UI {
    final App app;
    final Clinic c;

    UI(App app) {
        this.app = app;
        c = app.clinic;
    }

    interface Action {
        void run() throws Exception;
    }

    static String money(double d) {
        return String.format(Locale.US, "%,.2f", d);
    }

    static String stamp(LocalDateTime t) {
        return t.format(DateTimeFormatter.ofPattern("dd MMM yy • HH:mm", Locale.ENGLISH));
    }

    static String nice(Object value) {
        String s = value.toString().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static String id(User d) {
        return Integer.toString(d.getId());
    }

    static String pid(Patient p) {
        return p.getId().toString();
    }

    String patient(String id) {
        return c.patients.findPatientById(id).getDetails().name();
    }

    String doctor(String id) {
        return c.users.findDoctorById(id).getName();
    }

    static String person(Patient p) {
        return p.getDetails().name()
                + "  •  "
                + p.getDetails().phone()
                + "  •  "
                + pid(p).substring(0, 8);
    }

    static <T extends Node> T style(T n, String s) {
        n.getStyleClass().add(s);
        return n;
    }

    static Label label(String text, String s) {
        return style(new Label(text), s);
    }

    static Label hint(String s) {
        var l = label(s, "muted");
        l.setWrapText(true);
        return l;
    }

    static Label title(String s) {
        return label(s, "heading");
    }

    static VBox box(Node... nodes) {
        return new VBox(12, nodes);
    }

    static VBox card(Node... nodes) {
        return style(box(nodes), "card");
    }

    static HBox row(Node... nodes) {
        var h = new HBox(10, nodes);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    static FlowPane bar(Node... nodes) {
        return new FlowPane(9, 9, nodes);
    }

    static <N extends Region> N grow(N n) {
        HBox.setHgrow(n, Priority.ALWAYS);
        n.setMaxWidth(Double.MAX_VALUE);
        return n;
    }

    static Region space() {
        return grow(new Region());
    }

    static VBox field(String name, Control input) {
        input.setMaxWidth(Double.MAX_VALUE);
        return grow(new VBox(5, label(name, "caption"), input));
    }

    static TextField text(String value) {
        return new TextField(value);
    }

    static DatePicker date(LocalDate d) {
        var x = new DatePicker(d);
        x.setEditable(false);
        x.setPrefWidth(147);
        return x;
    }

    static int integer(TextField t) {
        return Integer.parseInt(t.getText().strip());
    }

    static double amount(TextField t) {
        double v = new java.math.BigDecimal(t.getText().strip()).setScale(2).doubleValue();
        if (!Double.isFinite(v) || v < 0)
            throw new IllegalArgumentException("Enter a non-negative amount.");
        return v;
    }

    static <T> T need(T t) {
        if (t == null) throw new IllegalArgumentException("Select an entry first.");
        return t;
    }

    static <T> ComboBox<T> choices(Collection<T> values, Function<T, String> format) {
        var b = new ComboBox<T>();
        b.setConverter(
                new StringConverter<>() {
                    public T fromString(String s) {
                        return null;
                    }

                    public String toString(T v) {
                        return v == null ? "" : format.apply(v);
                    }
                });
        b.getItems().setAll(values);
        b.getSelectionModel().selectFirst();
        return b;
    }

    static ComboBox<String> options(String... v) {
        return choices(List.of(v), s -> s);
    }

    static void run(Action action) {
        try {
            action.run();
        } catch (Exception ex) {
            error(ex);
        }
    }

    static void error(Throwable ex) {
        String msg =
                ex instanceof NumberFormatException
                        ? "Check the numeric fields."
                        : ex instanceof ArithmeticException
                                ? "Check the quantity or precision of the amount."
                                : Objects.toString(ex.getMessage(), ex.getClass().getSimpleName());
        var a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText("Couldn’t finish this action");
        a.showAndWait();
    }

    static Button btn(String name, Action action) {
        var b = new Button(name);
        b.setOnAction(e -> run(action));
        return b;
    }

    static Button primary(String name, Action action) {
        return style(btn(name, action), "primary");
    }

    static Button danger(String name, Action action) {
        return style(
                btn(
                        name,
                        () -> {
                            var a =
                                    new Alert(
                                            Alert.AlertType.CONFIRMATION,
                                            "Confirm this action on the selected record.",
                                            ButtonType.CANCEL,
                                            ButtonType.OK);
                            a.setHeaderText(name + "?");
                            if (a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK)
                                action.run();
                        }),
                "danger");
    }

    static ScrollPane scroll(Node n) {
        var p = new ScrollPane(n);
        p.setFitToWidth(true);
        p.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return p;
    }

    void save(String message, Action action) throws Exception {
        app.commit(message, action);
    }

    void form(String title, Node contents, String action, String message, Action submit) {
        form(title, contents, action, message, () -> {}, submit);
    }

    void form(
            String title,
            Node contents,
            String action,
            String message,
            Action validate,
            Action submit) {
        var d = new Dialog<Void>();
        d.initOwner(app.stage);
        d.setTitle(title);
        var p = d.getDialogPane();
        p.getStylesheets().add(App.CSS);
        var body = box(label(title, "pageTitle"), contents);
        body.setPadding(new Insets(10, 16, 12, 16));
        var pane = scroll(body);
        pane.setPrefViewportWidth(570);
        pane.setMaxHeight(
                Math.min(
                        630, javafx.stage.Screen.getPrimary().getVisualBounds().getHeight() - 180));
        p.setContent(pane);
        p.getButtonTypes().add(ButtonType.CANCEL);
        if (submit != null) {
            var ok = new ButtonType(action, ButtonBar.ButtonData.OK_DONE);
            p.getButtonTypes().add(ok);
            style(p.lookupButton(ok), "primary")
                    .addEventFilter(
                            javafx.event.ActionEvent.ACTION,
                            e -> {
                                e.consume();
                                try {
                                    validate.run();
                                    save(message, submit);
                                    d.close();
                                } catch (Exception ex) {
                                    if (c != app.clinic) d.close();
                                    error(ex);
                                }
                            });
        }
        d.showAndWait();
    }

    void view(String title, Node content) {
        form(title, content, null, null, null);
    }

    void read(String title, String content) {
        var area = new TextArea(content);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(18);
        view(title, area);
    }

    static <T> TableView<T> table(Collection<T> items) {
        var t = new TableView<T>();
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        t.setPlaceholder(hint("No matching records"));
        t.setPrefHeight(368);
        t.getItems().setAll(items);
        return t;
    }

    static <T> void col(TableView<T> table, String title, int width, Function<T, ?> fn) {
        TableColumn<T, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(
                x -> new ReadOnlyStringWrapper(Objects.toString(fn.apply(x.getValue()), "—")));
        col.setComparator(
                (a, b) -> {
                    try {
                        return Double.compare(
                                Double.parseDouble(a.replace(",", "")),
                                Double.parseDouble(b.replace(",", "")));
                    } catch (NumberFormatException ex) {
                        return a.compareToIgnoreCase(b);
                    }
                });
        col.setCellFactory(
                k ->
                        new TableCell<>() {
                            protected void updateItem(String value, boolean empty) {
                                super.updateItem(value, empty);
                                setText(null);
                                setGraphic(null);
                                setTooltip(null);
                                if (!empty && value != null) {
                                    setTooltip(new Tooltip(value));
                                    if (title.equals("Status")) {
                                        Label l = label(nice(value), "badge");
                                        if (value.matches(
                                                ".*(PARTIAL|PENDING|WAITING|UNPAID|CALLED|LOW).*"))
                                            style(l, "amber");
                                        if (value.matches(
                                                ".*(NO_SHOW|CANCELLED|INACTIVE|EXPIRED).*"))
                                            style(l, "red");
                                        setGraphic(l);
                                    } else setText(value);
                                }
                            }
                        });
        table.getColumns().add(col);
    }

    static <T> T selected(TableView<T> table) {
        return need(table.getSelectionModel().getSelectedItem());
    }

    static <T> TextField search(TableView<T> table, String prompt, Function<T, String> fn) {
        var data = List.copyOf(table.getItems());
        var q = text("");
        q.setPromptText(prompt);
        q.setPrefWidth(280);
        q.textProperty()
                .addListener(
                        (o, b, v) -> {
                            table.getItems()
                                    .setAll(
                                            data.stream()
                                                    .filter(
                                                            x ->
                                                                    fn.apply(x)
                                                                            .toLowerCase()
                                                                            .contains(
                                                                                    v.strip()
                                                                                            .toLowerCase()))
                                                    .toList());
                            table.sort();
                        });
        return q;
    }

    static HBox stats(Object... pairs) {
        var line = row();
        for (int i = 0; i < pairs.length; i += 2) {
            var tile =
                    card(
                            label(pairs[i].toString(), "muted"),
                            label(pairs[i + 1].toString(), "number"));
            tile.setPrefWidth(150);
            tile.setSpacing(6);
            line.getChildren().add(grow(tile));
        }
        return line;
    }
}
