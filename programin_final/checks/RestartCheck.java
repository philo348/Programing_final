import billing.*;

import hospital.storage.Clinic;

import services.Demo;

import java.nio.file.*;
import java.time.*;
import java.util.*;

public class RestartCheck {
    static void test(boolean pass) {
        if (!pass) throw new AssertionError();
    }

    public static void main(String[] args) throws Exception {
        var path = Files.createTempDirectory("restart");
        try (var c = Clinic.open(path)) {
            Demo.seed(c);
        }
        try (var c = Clinic.open(path)) {
            c.users.login("doctor", "demo");
            test(c.users.getActiveDoctorsByDepartment("Cardiology").size() == 1);
            try {
                c.billing.getAllInvoices();
                throw new AssertionError();
            } catch (SecurityException ok) {
            }
            try {
                c.desk.bookAppointment("missing", "5", LocalDate.now().atTime(11, 30));
                throw new AssertionError();
            } catch (IllegalArgumentException ok) {
            }
            try {
                c.desk.registerPatient("Patient", "abc", "Address", LocalDate.now(), "X");
                throw new AssertionError();
            } catch (IllegalArgumentException ok) {
            }
            var a = c.queue.callNextPatient("5");
            test(a == c.appointments.findAppointmentById(a.getAppointmentId()));
            test(c.queue.isCalled(a.getAppointmentId()));
            var rx = c.pharmacy.getPendingPrescriptions().getFirst();
            test(c.pharmacy.dispensePrescription(rx.getPrescriptionId(), true) == 47);
            test(c.pharmacy.remaining(rx).equals(List.of(0, 2, 0)));
            c.save("Partial");
        }
        try (var c = Clinic.open(path);
                var stale = Clinic.open(path)) {
            var rx = c.pharmacy.getPendingPrescriptions().getFirst();
            test(c.pharmacy.remaining(rx).equals(List.of(0, 2, 0)));
            test(c.reports.getLowStockReport(0).get("Sample A") == 0);
            try {
                c.pharmacy.dispensePrescription(rx.getPrescriptionId(), true);
                throw new AssertionError();
            } catch (IllegalStateException ok) {
                test(c.pharmacy.fills().size() == 1);
            }
            c.stock.addBatch("Sample A", 20, 4, LocalDate.now().plusDays(7), 20);
            test(c.pharmacy.dispensePrescription(rx.getPrescriptionId(), false) == 40);
            test(
                    c.stock.checkAvailability("Sample A") == 2
                            && c.stock.checkAvailability("Sample B") == 31);
            c.users.login("billing", "demo");
            test(c.reports.getOutstandingBalanceTotal() == 200);
            var rounding = new Invoice("T", "P", LocalDateTime.now());
            rounding.addItem(new InvoiceItem("Test", 1, 10.01));
            rounding.setDiscountStrategy(new PercentageDiscountStrategy(25));
            test(rounding.getDiscount() == 2.50);
            var due = c.charges();
            var invoice =
                    c.invoice(due.getFirst().patient(), due, List.of(), new NoDiscountStrategy());
            test(invoice.getTotal() == 87 && c.charges().isEmpty());
            c.save("Settled stock");
            try {
                stale.save("Stale");
                throw new AssertionError();
            } catch (java.io.IOException ok) {
                test(ok.getMessage().contains("Another session"));
            }
        }
        try (var c = Clinic.open(path)) {
            c.users.login("admin", "demo");
            test(c.charges().isEmpty() && c.billing.getAllInvoices().size() == 2);
            test(c.pharmacy.getPendingPrescriptions().isEmpty() && c.pharmacy.fills().size() == 2);
            test(c.dashboard.getTodaysRevenue() == 150);
            test(c.patients.searchPatients("Laila").getFirst().getLatestVisit().doctorId() == 5);
            test(c.queue.getWaitingQueue("5").size() == 1);
        }
        System.out.println(
                "PASS snapshot, session conflict, role login, FEFO, repeated lines, refill and"
                    + " billing");
    }
}
