package gui;

import javafx.scene.*;
import javafx.scene.control.*;

import pharmacy.model.*;

import services.PharmacyService.Fill;

import java.time.*;
import java.util.*;

final class Dispensary extends UI {
    Dispensary(App a) {
        super(a);
    }

    Node orders() {
        var all = c.pharmacy.orders().stream().map(MedicationOrder.class::cast).toList();
        var t =
                table(
                        all.stream()
                                .sorted(
                                        Comparator.comparing(
                                                r -> r.getStatus().equals("DISPENSED")))
                                .toList());
        col(t, "Prescription", 135, MedicationOrder::getPrescriptionId);
        col(t, "Patient", 140, x -> patient(x.patientId));
        col(t, "Doctor", 125, x -> doctor(x.doctorId));
        col(
                t,
                "Units due",
                90,
                x -> c.pharmacy.remaining(x).stream().mapToLong(Integer::longValue).sum());
        col(t, "Status", 190, MedicationOrder::getStatus);
        return box(
                stats(
                        "Open orders",
                        c.pharmacy.getPendingPrescriptions().size(),
                        "Partially filled",
                        all.stream().filter(r -> r.getStatus().startsWith("PARTIAL")).count(),
                        "Dispensing events",
                        c.pharmacy.fills().size()),
                card(
                        bar(
                                search(
                                        t,
                                        "Patient, order or status",
                                        x -> x.asText() + patient(x.patientId) + x.getStatus()),
                                primary("Review prescription", () -> review(selected(t)))),
                        t));
    }

    void review(MedicationOrder rx) {
        var left = c.pharmacy.remaining(rx);
        var content =
                box(
                        hint(rx.getPrescriptionId() + "   •   Dr. " + doctor(rx.doctorId)),
                        title("Prescribed items"));
        var stock = new TreeMap<String, Integer>(String.CASE_INSENSITIVE_ORDER);
        for (var b : c.pharmacy.getAllBatches())
            if (!b.isExpired()) stock.merge(b.getMedicationName(), b.getCount(), Integer::sum);
        long total = 0;
        for (int i = 0; i < left.size(); i++) {
            var line = rx.getItems().get(i);
            int available = stock.getOrDefault(line.medicine(), 0);
            int units = Math.min(available, left.get(i));
            total += units;
            stock.put(line.medicine(), available - units);
            content.getChildren()
                    .add(
                            card(
                                    hint(line.toString()),
                                    label(
                                            "Filled  "
                                                    + (line.quantity() - left.get(i))
                                                    + "     •     Due  "
                                                    + left.get(i)
                                                    + "     •     Available for this line  "
                                                    + units,
                                            "caption")));
        }
        content.getChildren()
                .add(
                        hint(
                                "Stock is allocated in line order using the closest eligible expiry"
                                    + " first."));
        if (total == 0) {
            content.getChildren()
                    .add(
                            title(
                                    rx.getStatus().equals("DISPENSED")
                                            ? "Completed"
                                            : "Awaiting restock"));
            view(patient(rx.patientId), content);
            return;
        }
        var partial = new CheckBox("Allow partial fill • keep missing units open");
        content.getChildren().add(partial);
        boolean shortfall = total < left.stream().mapToLong(Integer::longValue).sum();
        form(
                patient(rx.patientId),
                content,
                "Dispense " + total + " units",
                "Dispensed • see dispensing log for cost",
                () -> {
                    if (shortfall && !partial.isSelected())
                        throw new IllegalArgumentException(
                                "Insufficient stock. Enable partial fill or wait for restocking.");
                },
                () ->
                        c.pharmacy.dispensePrescription(
                                rx.getPrescriptionId(), partial.isSelected()));
    }

    Node log() {
        var t = table(c.pharmacy.fills().reversed());
        col(t, "Time", 160, x -> stamp(x.time()));
        col(t, "Order", 135, Fill::orderId);
        col(
                t,
                "Patient",
                135,
                x ->
                        patient(
                                ((MedicationOrder) c.pharmacy.findPrescriptionById(x.orderId()))
                                        .patientId));
        col(t, "Units", 180, Fill::quantities);
        col(t, "EGP", 90, x -> money(x.cost()));
        return card(search(t, "Order or medicine", f -> f.orderId() + f.quantities()), t);
    }

    Node stock() {
        var t = table(c.pharmacy.getAllBatches());
        col(t, "Medicine", 155, MedicationBatch::getMedicationName);
        col(t, "Units", 70, MedicationBatch::getCount);
        col(t, "Unit EGP", 85, x -> money(x.getPrice()));
        col(t, "Expires", 115, MedicationBatch::getExpirationDate);
        col(t, "Temp °C", 80, MedicationBatch::getTemperature);
        col(t, "Status", 110, x -> x.isExpired() ? "EXPIRED" : "IN STOCK");
        return box(
                stats(
                        "Batches",
                        t.getItems().size(),
                        "Low stock • ≤ 5",
                        c.reports.getLowStockReport(5).size(),
                        "Expire in 30 days",
                        c.reports.getExpiringSoonReport(30).size()),
                card(
                        bar(
                                search(t, "Find medicine", MedicationBatch::getMedicationName),
                                primary("+ Batch", this::add),
                                btn(
                                        "Set price",
                                        () -> {
                                            var b = selected(t);
                                            var price = text("" + b.getPrice());
                                            form(
                                                    b.getMedicationName(),
                                                    field("New unit price for all batches", price),
                                                    "Update",
                                                    "Price saved",
                                                    () -> {
                                                        if (!c.stock.updatePrice(
                                                                b.getMedicationName(),
                                                                amount(price)))
                                                            throw new IllegalArgumentException(
                                                                    "Unable to change price.");
                                                    });
                                        }),
                                btn(
                                        "Adjust stock",
                                        () -> {
                                            var b = selected(t);
                                            var q = text("1");
                                            form(
                                                    b.getMedicationName(),
                                                    field(
                                                            "Units to remove • nearest expiry"
                                                                + " first",
                                                            q),
                                                    "Confirm removal",
                                                    "Stock adjusted",
                                                    () -> {
                                                        if (!c.stock.removeUnit(
                                                                b.getMedicationName(), integer(q)))
                                                            throw new IllegalArgumentException(
                                                                    "Check the available"
                                                                        + " quantity.");
                                                    });
                                        }),
                                danger(
                                        "Clear expired",
                                        () ->
                                                save(
                                                        "Expired batches cleared",
                                                        c.stock::removeExpiredMedicine))),
                        t,
                        hint("Low stock by medicine   •   " + c.reports.getLowStockReport(5))));
    }

    void add() {
        var name = text("");
        var price = text("");
        var qty = text("");
        var temp = text("20");
        var expiry = date(LocalDate.now().plusMonths(6));
        form(
                "Receive stock",
                box(
                        field("Medicine", name),
                        row(field("Unit price • EGP", price), field("Units", qty)),
                        row(field("Expires", expiry), field("Temperature • °C", temp)),
                        hint(
                                "Up to 100 units per medicine. Each batch needs a distinct expiry"
                                    + " date.")),
                "Save batch",
                "Batch received",
                () -> {
                    if (!c.pharmacy.addBatch(
                            new MedicationBatch(
                                    name.getText(),
                                    amount(price),
                                    integer(qty),
                                    1,
                                    expiry.getValue(),
                                    integer(temp))))
                        throw new IllegalArgumentException(
                                "Check quantity, expiry and duplicate batches.");
                });
    }
}
