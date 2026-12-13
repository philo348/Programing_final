package services;

import appointments.Appointment;
import billing.Invoice;
import billing.Payment;
import hospital.departments.DepartmentComponent;
import pharmacy.model.MedicationBatch;
import java.time.LocalDate;
import java.util.*;

public class ReportService {
    private final BillingOperations billing;
    private final Repository<Appointment> appointments;
    private final PharmacyService pharmacy;
    private final UserService users;

    public ReportService(BillingOperations billing,
                         Repository<Appointment> appointments,
                         PharmacyService pharmacy, UserService users) {
        this.billing = billing;
        this.appointments = appointments;
        this.pharmacy = pharmacy;
        this.users = users;
    }

    private void validateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null || start.isAfter(end))
            throw new IllegalArgumentException("Invalid date range.");
    }

    public double getRevenueBetween(LocalDate start, LocalDate end) {
        validateRange(start, end);
        double total = 0;
        for (Invoice invoice : billing.getAllInvoices()) {
            for (Payment payment : invoice.getPayments()) {
                LocalDate date = payment.getTimestamp().toLocalDate();
                if (!date.isBefore(start) && !date.isAfter(end))
                    total += payment.getAmount();
            }
        }
        return total;
    }

    public List<Invoice> getUnpaidAndPartiallyPaidInvoices() {
        List<Invoice> result = new ArrayList<>();
        for (Invoice invoice : billing.getAllInvoices()) {
            if (!"PAID".equals(invoice.getStatus())) result.add(invoice);
        }
        return result;
    }

    public double getOutstandingBalanceTotal() {
        double total = 0;
        for (Invoice invoice : getUnpaidAndPartiallyPaidInvoices())
            total += invoice.getRemainingBalance();
        return total;
    }

    // Shared with DashboardService. Each appointment is read once.
    List<Appointment> appointmentsBetween(LocalDate start, LocalDate end) {
        validateRange(start, end);
        List<Appointment> result = new ArrayList<>();
        synchronized (appointments) {
            for (Appointment a : appointments.findAll()) {
                LocalDate date = a.getDateTime().toLocalDate();
                if (!date.isBefore(start) && !date.isAfter(end)) result.add(a);
            }
        }
        return result;
    }

    public Map<String, Integer> getAppointmentStatusBreakdown(
            LocalDate start, LocalDate end) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String status : List.of("BOOKED", "CHECKED_IN", "IN_PROGRESS",
                "COMPLETED", "CANCELLED", "NO_SHOW"))
            counts.put(status, 0);

        for (Appointment a : appointmentsBetween(start, end))
            counts.merge(a.getStatus(), 1, Integer::sum);
        return counts;
    }

    public Map<String, Integer> getAppointmentsPerDepartment(
            LocalDate start, LocalDate end) {
        Map<String, Integer> counts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (DepartmentComponent department : users.getDepartments())
            counts.put(department.getName(), 0);

        // AppointmentService stores the direct department name in departmentId.
        for (Appointment a : appointmentsBetween(start, end))
            counts.merge(a.getDepartmentId(), 1, Integer::sum);
        return counts;
    }

    public Map<String, Integer> getLowStockReport(int threshold) {
        if (threshold < 0) throw new IllegalArgumentException("Negative threshold.");
        Map<String, Integer> totals = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String name : pharmacy.catalog()) totals.put(name, 0);
        for (MedicationBatch batch : pharmacy.getAllBatches()) {
            int usable = batch.isExpired() ? 0 : batch.getCount();
            totals.merge(batch.getMedicationName(), usable, Integer::sum);
        }
        totals.values().removeIf(count -> count > threshold);
        return totals;
    }

    public List<MedicationBatch> getExpiringSoonReport(int daysAhead) {
        if (daysAhead < 0) throw new IllegalArgumentException("Negative day count.");
        LocalDate today = LocalDate.now();
        LocalDate cutoff = today.plusDays(daysAhead);
        List<MedicationBatch> result = new ArrayList<>();
        for (MedicationBatch batch : pharmacy.getAllBatches()) {
            LocalDate expiry = batch.getExpirationDate();
            if (!expiry.isBefore(today) && !expiry.isAfter(cutoff))
                result.add(batch);
        }
        result.sort(Comparator.comparing(MedicationBatch::getExpirationDate));
        return result;
    }

    public double getTotalInventoryValue() {
        double total = 0;
        for (MedicationBatch batch : pharmacy.getAllBatches()) {
            if (!batch.isExpired()) total += batch.getCount() * batch.getPrice();
        }
        return total;
    }
}
