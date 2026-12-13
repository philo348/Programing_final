package gui;

import billing.*;

import hospital.storage.Clinic.Charge;

import javafx.scene.*;
import javafx.scene.control.*;

import java.util.*;

final class Finance extends UI {
    Finance(App a) {
        super(a);
    }

    Node invoices() {
        var t = table(c.billing.getAllInvoices().reversed());
        col(t, "Invoice", 140, Invoice::getInvoiceId);
        col(t, "Patient", 130, x -> patient(x.getPatientId()));
        col(t, "Total", 90, x -> money(x.getTotal()));
        col(t, "Paid", 90, x -> money(x.getAmountPaid()));
        col(t, "Due", 90, x -> money(x.getRemainingBalance()));
        col(t, "Status", 158, Invoice::getStatus);
        return box(
                stats(
                        "Revenue today • EGP",
                        money(c.dashboard.getTodaysRevenue()),
                        "Outstanding • EGP",
                        money(c.reports.getOutstandingBalanceTotal()),
                        "Unbilled items",
                        c.charges().size()),
                card(
                        bar(
                                search(
                                        t,
                                        "Patient, invoice or status",
                                        x ->
                                                patient(x.getPatientId())
                                                        + x.getPatientId()
                                                        + x.getInvoiceId()
                                                        + x.getStatus()),
                                primary("+ Invoice", () -> create(null)),
                                btn("Details", () -> details(selected(t))),
                                btn("Take payment", () -> pay(selected(t)))),
                        t));
    }

    void details(Invoice x) {
        var body =
                box(
                        title(patient(x.getPatientId())),
                        hint(stamp(x.getCreatedAt()) + "   •   " + nice(x.getStatus())));
        for (var line : x.getItems())
            body.getChildren()
                    .add(
                            row(
                                    hint(line.getDescription() + " × " + line.getQuantity()),
                                    space(),
                                    title(money(line.getAmount()))));
        body.getChildren()
                .addAll(
                        new Separator(),
                        hint(
                                "Subtotal   "
                                        + money(x.getSubtotal())
                                        + "     •     Discount   "
                                        + money(x.getDiscount())),
                        title("Total EGP " + money(x.getTotal())),
                        hint(
                                "Paid   "
                                        + money(x.getAmountPaid())
                                        + "     •     Due   "
                                        + money(x.getRemainingBalance())),
                        title("Payment history"));
        if (x.getPayments().isEmpty()) body.getChildren().add(hint("No payments recorded."));
        for (var p : x.getPayments())
            body.getChildren()
                    .add(
                            hint(
                                    stamp(p.getTimestamp())
                                            + "   •   "
                                            + p.getMethod()
                                            + "   •   "
                                            + money(p.getAmount())));
        view(x.getInvoiceId(), body);
    }

    void pay(Invoice x) {
        if ("PAID".equals(x.getStatus())) throw new IllegalArgumentException("Already paid.");
        var sum = text(String.format(Locale.ROOT, "%.2f", x.getRemainingBalance()));
        var method = options("Cash", "Card", "Transfer");
        form(
                "Record payment",
                box(
                        title(patient(x.getPatientId())),
                        hint(
                                x.getInvoiceId()
                                        + "   •   Remaining EGP "
                                        + money(x.getRemainingBalance())),
                        row(field("Amount • EGP", sum), field("Method", method))),
                "Confirm payment",
                "Payment recorded",
                () -> {
                    if (amount(sum) <= 0 || amount(sum) - x.getRemainingBalance() > 0.0001)
                        throw new IllegalArgumentException(
                                "Payment must be positive and within the outstanding balance.");
                },
                () -> c.billing.recordPayment(x.getInvoiceId(), amount(sum), method.getValue()));
    }

    Node charges() {
        var t = table(c.charges());
        col(t, "Patient", 175, x -> patient(x.patient()));
        col(t, "Charge", 370, Charge::description);
        col(t, "EGP", 110, x -> money(x.price()));
        return card(
                bar(
                        search(
                                t,
                                "Patient or service",
                                x -> patient(x.patient()) + x.description()),
                        primary("Prepare invoice", () -> create(selected(t).patient()))),
                t,
                hint(
                        "Each completed consultation and each pharmacy fill can be invoiced once."
                            + " Choose the items to include when preparing the invoice."));
    }

    void create(String preselect) {
        var people = choices(c.patients.searchPatients(""), UI::person);
        if (preselect != null) people.setValue(c.patients.findPatientById(preselect));
        var lines = box();
        var checks = new LinkedHashMap<Charge, CheckBox>();
        var extras = new ListView<InvoiceItem>();
        extras.setPrefHeight(82);
        Runnable load =
                () -> {
                    checks.clear();
                    lines.getChildren().clear();
                    extras.getItems().clear();
                    for (var line : c.charges())
                        if (people.getValue() != null
                                && line.patient().equals(pid(people.getValue()))) {
                            var check =
                                    new CheckBox(
                                            line.description() + "   •   " + money(line.price()));
                            check.setSelected(true);
                            check.setWrapText(true);
                            checks.put(line, check);
                            lines.getChildren().add(check);
                        }
                    if (checks.isEmpty())
                        lines.getChildren().add(hint("No open charges. Add a service below."));
                };
        people.setOnAction(e -> load.run());
        load.run();
        var name = text("");
        var value = text("");
        var qty = text("1");
        var add =
                btn(
                        "+ Add service",
                        () -> {
                            extras.getItems()
                                    .add(
                                            new InvoiceItem(
                                                    name.getText(), integer(qty), amount(value)));
                            name.clear();
                            value.clear();
                            qty.setText("1");
                        });
        var type = options("None", "Fixed", "Percentage", "Insurance");
        var discount = text("0");
        var cap = text("0");
        form(
                "Prepare invoice",
                box(
                        field("Patient", people),
                        title("Unbilled items • EGP"),
                        lines,
                        row(
                                field("Other service or test", name),
                                field("Quantity", qty),
                                field("Unit EGP", value)),
                        bar(
                                add,
                                btn(
                                        "Remove service",
                                        () ->
                                                extras.getItems()
                                                        .remove(
                                                                need(
                                                                        extras.getSelectionModel()
                                                                                .getSelectedItem())))),
                        extras,
                        row(
                                field("Discount", type),
                                field("EGP or %", discount),
                                field("Insurance cap • EGP", cap))),
                "Issue invoice",
                "Invoice issued",
                () -> {
                    if (!name.getText().isBlank() || !value.getText().isBlank())
                        throw new IllegalArgumentException("Add or clear the extra service.");
                    DiscountStrategy strategy =
                            switch (type.getValue()) {
                                case "Fixed" -> new FixedDiscountStrategy(amount(discount));
                                case "Percentage" ->
                                        new PercentageDiscountStrategy(amount(discount));
                                case "Insurance" ->
                                        new InsuranceDiscountStrategy(
                                                amount(discount), amount(cap));
                                default -> new NoDiscountStrategy();
                            };
                    c.invoice(
                            pid(need(people.getValue())),
                            checks.keySet().stream()
                                    .filter(x -> checks.get(x).isSelected())
                                    .toList(),
                            extras.getItems(),
                            strategy);
                    app.page = "Invoices";
                });
    }

    record Receipt(Invoice bill, Payment payment) {}

    Node payments() {
        var t =
                table(
                        c.billing.getAllInvoices().stream()
                                .flatMap(b -> b.getPayments().stream().map(p -> new Receipt(b, p)))
                                .sorted(
                                        Comparator.comparing(
                                                        (Receipt x) -> x.payment.getTimestamp())
                                                .reversed())
                                .toList());
        col(t, "Time", 160, x -> stamp(x.payment.getTimestamp()));
        col(t, "Invoice", 145, x -> x.bill.getInvoiceId());
        col(t, "Patient", 130, x -> patient(x.bill.getPatientId()));
        col(t, "Method", 100, x -> x.payment.getMethod());
        col(t, "Amount • EGP", 105, x -> money(x.payment.getAmount()));
        return card(
                bar(
                        search(
                                t,
                                "Name, method or invoice",
                                x ->
                                        patient(x.bill.getPatientId())
                                                + x.bill.getInvoiceId()
                                                + x.payment.getMethod()),
                        btn("Invoice details", () -> details(selected(t).bill))),
                t);
    }
}
