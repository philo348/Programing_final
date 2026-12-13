package gui;

import hospital.users.Administrator;

import javafx.scene.*;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.*;
import java.util.*;

final class Reports extends UI {
    Reports(App a) {
        super(a);
    }

    Node overview() {
        var d = c.dashboard;
        var today = LocalDate.now();
        var counts = c.reports.getAppointmentStatusBreakdown(today, today);
        var chart = new BarChart<String, Number>(new CategoryAxis(), new NumberAxis());
        chart.setAnimated(false);
        chart.setLegendVisible(false);
        chart.setPrefHeight(200);
        chart.setCategoryGap(25);
        var s = new XYChart.Series<String, Number>();
        d.getWeeklyAppointmentOverview(today)
                .forEach(
                        (date, n) ->
                                s.getData()
                                        .add(
                                                new XYChart.Data<>(
                                                        nice(date.getDayOfWeek()).substring(0, 3),
                                                        n)));
        chart.getData().add(s);
        var activity = card(title("Recent activity"));
        for (var x : d.getRecentActivities(6)) activity.getChildren().add(hint(x));
        activity.setPrefWidth(300);
        activity.setMinWidth(215);
        var graph = grow(card(row(title("Appointments"), space(), hint("Next 7 days")), chart));
        graph.setMinWidth(345);
        var t = new FrontDesk(app).appointments(d.getTodaysSchedule());
        t.setPrefHeight(225);
        return box(
                stats(
                        "Patients",
                        d.getTotalRegisteredPatients(),
                        "Today’s visits",
                        d.getTodaysAppointmentsCount(),
                        "Waiting",
                        d.getTotalWaitingQueueCount(),
                        "Completed",
                        counts.get("COMPLETED"),
                        "Cancelled",
                        counts.get("CANCELLED")),
                row(graph, activity),
                card(
                        row(
                                title("Today’s schedule"),
                                space(),
                                btn("Open schedule", () -> app.go("Schedule"))),
                        t),
                stats(
                        "Collected today • EGP",
                        money(d.getTodaysRevenue()),
                        "Low stock • ≤ 5 units",
                        d.getLowStockAlertCount(5),
                        "Awaiting check-in",
                        d.getAwaitingCheckInCount()));
    }

    Node breakdown(String name, Map<String, Integer> counts) {
        var b = grow(card(title(name)));
        b.setPrefWidth(320);
        int max = counts.values().stream().mapToInt(x -> x).max().orElse(1);
        counts.forEach(
                (key, n) -> {
                    var l =
                            hint(
                                    key.contains("_") || key.equals(key.toUpperCase())
                                            ? nice(key)
                                            : key);
                    l.setPrefWidth(138);
                    var progress = grow(new ProgressBar(n / (double) Math.max(max, 1)));
                    progress.setPrefWidth(100);
                    b.getChildren().add(row(l, progress, label(n.toString(), "caption")));
                });
        return b;
    }

    Node reports() {
        boolean admin = c.users.getCurrentUser() instanceof Administrator;
        var start = date(LocalDate.now().withDayOfMonth(1));
        var end = date(LocalDate.now());
        var low = text("5");
        low.setPrefWidth(80);
        var days = text("30");
        days.setPrefWidth(80);
        var results = box();
        var r = c.reports;
        Runnable update =
                () -> {
                    var from = need(start.getValue());
                    var to = need(end.getValue());
                    var panel =
                            box(
                                    stats(
                                            "Collected • EGP",
                                            money(r.getRevenueBetween(from, to)),
                                            "All outstanding • EGP",
                                            money(r.getOutstandingBalanceTotal()),
                                            "Open invoices",
                                            r.getUnpaidAndPartiallyPaidInvoices().size()));
                    if (admin)
                        panel.getChildren()
                                .add(
                                        row(
                                                breakdown(
                                                        "Visit status",
                                                        r.getAppointmentStatusBreakdown(from, to)),
                                                breakdown(
                                                        "By department",
                                                        r.getAppointmentsPerDepartment(from, to))));
                    var due = table(r.getUnpaidAndPartiallyPaidInvoices());
                    due.setPrefHeight(185);
                    col(due, "Invoice", 170, x -> x.getInvoiceId());
                    col(due, "Patient", 160, x -> patient(x.getPatientId()));
                    col(due, "Status", 155, x -> x.getStatus());
                    col(due, "Balance • EGP", 120, x -> money(x.getRemainingBalance()));
                    panel.getChildren().add(card(title("Open balances • all dates"), due));
                    if (admin) {
                        var inventory =
                                card(
                                        title(
                                                "Current stock   •   EGP "
                                                        + money(r.getTotalInventoryValue())),
                                        hint("Low stock   " + r.getLowStockReport(integer(low))),
                                        title("Expiring soon"));
                        var exp = r.getExpiringSoonReport(integer(days));
                        if (exp.isEmpty())
                            inventory.getChildren().add(hint("No batches in this period."));
                        for (var b : exp)
                            inventory
                                    .getChildren()
                                    .add(
                                            hint(
                                                    b.getMedicationName()
                                                            + "    •    "
                                                            + b.getExpirationDate()
                                                            + "    •    "
                                                            + b.getCount()
                                                            + " units"));
                        panel.getChildren().add(inventory);
                    }
                    results.getChildren().setAll(panel);
                };
        var filters = bar(field("From", start), field("Through", end));
        if (admin)
            filters.getChildren().addAll(field("Low ≤ units", low), field("Expiry days", days));
        filters.getChildren().add(primary("Apply", update::run));
        update.run();
        return box(filters, results);
    }
}
