package services;

import billing.NoDiscountStrategy;

import hospital.departments.Department;
import hospital.schedules.*;
import hospital.storage.Clinic;

import pharmacy.model.MedicationOrder;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;

// Synthetic records for the isolated demonstration workspace.
public final class Demo {
    public static void seed(Clinic c) throws Exception {
        c.initialize("Salma Hassan", "admin", "demo");
        var u = c.users;
        u.login("admin", "demo");
        u.registerUser("RECEPTIONIST", 2, "Omar Ali", "desk", "demo");
        u.registerUser("PHARMACIST", 3, "Yara Salem", "pharmacy", "demo");
        u.registerUser("ACCOUNTANT", 4, "Malek Sami", "billing", "demo");
        var cardio = (Department) u.getDepartments().get(0);
        u.addSpecialty(cardio, "Cardiac imaging");
        var shifts = new WorkingSchedule();
        for (var day : DayOfWeek.values())
            shifts.addShift(new WorkingShift(day, LocalTime.of(9, 0), LocalTime.of(17, 0)));
        u.addDoctor(
                5,
                "Mona Adel",
                "doctor",
                "demo",
                u.getDepartments().getLast(),
                "Imaging",
                shifts,
                30,
                new BigDecimal("350"));
        u.addDoctor(
                6,
                "Karim Fathy",
                "karim",
                "demo",
                u.getDepartments().get(1),
                "Pediatrics",
                shifts,
                30,
                new BigDecimal("250"));
        u.activateDoctor("5");
        u.activateDoctor("6");
        LocalDate today = LocalDate.now();
        c.stock.addBatch("Sample A", 10, 2, today.plusDays(12), 20);
        c.stock.addBatch("Sample A", 12, 1, today.plusDays(60), 20);
        c.stock.addBatch("Sample B", 15, 32, today.plusDays(90), 20);
        c.stock.addBatch("Sample C", 25, 16, today.plusDays(120), 20);
        String[] names = {
            "Laila Magdy",
            "Hana Adel",
            "Adam Mostafa",
            "Rana Said",
            "Tarek Sami",
            "Habiba Ali",
            "Youssef Amin",
            "Aya Nabil"
        };
        for (int i = 0; i < names.length; i++) {
            var patient =
                    c.desk.registerPatient(
                            names[i],
                            "0100000000" + i,
                            "Alexandria",
                            today.minusYears(20 + i),
                            "Family contact");
            var id = patient.getId().toString();
            var a =
                    c.desk.bookAppointment(
                            id, i < 5 ? "5" : "6", today.atTime(9 + i / 2, i % 2 * 30));
            if (i == 7) c.desk.cancelAppointment(a.getAppointmentId());
            if (i < 3 || i == 5) c.desk.checkInPatient(a.getAppointmentId(), i == 2);
            if (i == 0) {
                c.start(c.queue.callNextPatient("5"));
                var order =
                        new MedicationOrder(
                                a,
                                List.of(
                                        new MedicationOrder.Line(
                                                "Sample A",
                                                2,
                                                "Test dose",
                                                "Example",
                                                "Test period",
                                                "Demo only"),
                                        new MedicationOrder.Line(
                                                "sample a",
                                                3,
                                                "Test dose",
                                                "Example",
                                                "Test period",
                                                "Demo only"),
                                        new MedicationOrder.Line(
                                                "Sample B",
                                                1,
                                                "Test dose",
                                                "Example",
                                                "Test period",
                                                "Demo only")));
                c.visits.completeConsultation(
                        a.getAppointmentId(),
                        "Demo",
                        "Demo",
                        "Example assessment",
                        "Training record",
                        List.of(),
                        order);
                u.login("billing", "demo");
                var invoice = c.invoice(id, c.charges(), List.of(), new NoDiscountStrategy());
                c.billing.recordPayment(invoice.getInvoiceId(), 150, "Cash");
            }
            for (int day = 1; day <= 6; day++)
                if (i < (day * 3) % 7 + 1)
                    c.desk.bookAppointment(id, "5", today.plusDays(day).atTime(9 + i, 0));
        }
        u.logout();
        c.dashboard.logActivity("Payment recorded   •   EGP 150");
        c.dashboard.logActivity("Prescription sent to pharmacy");
        c.dashboard.logActivity("New patients checked in");
        c.save("Demo clinic ready");
    }
}
