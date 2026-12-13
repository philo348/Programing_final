package services;

import billing.DiscountStrategy;
import billing.Invoice;
import billing.InvoiceItem;
import billing.NoDiscountStrategy;
import billing.Payment;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import users.Doctor;

public class BillingService {
    private UserService userService;
    private List<Invoice> invoices;
    private int invoiceCounter;

    public BillingService(UserService userService) {
        this.userService = userService;
        this.invoices = new ArrayList<>();
        this.invoiceCounter = 100;
    }

    public Invoice generateVisitInvoice(String patientId, String doctorId,
                                        double medicationCharges, double extraTestCharges,
                                        DiscountStrategy discountStrategy) {
        Doctor doctor = userService.findDoctorById(doctorId);
        List<InvoiceItem> items = new ArrayList<>();
        items.add(new InvoiceItem("Consultation Fee - Dr. " + doctor.getName(), 1, doctor.getConsultationFee()));

        if (extraTestCharges > 0) {
            items.add(new InvoiceItem("Medical Tests", 1, extraTestCharges));
        }
        if (medicationCharges > 0) {
            items.add(new InvoiceItem("Dispensed Medication", 1, medicationCharges));
        }

        return generateInvoice(patientId, items, discountStrategy);
    }

    public Invoice generateInvoice(String patientId, List<InvoiceItem> items, double discountAmount) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Invoice must contain at least one billable item.");
        }

        String invoiceId = String.format("INV-2026-%04d", invoiceCounter++);
        Invoice invoice = new Invoice(invoiceId, patientId, LocalDateTime.now());
        for (int i = 0; i < items.size(); i++) {
            invoice.addItem(items.get(i));
        }
        invoice.setDiscount(discountAmount);
        invoices.add(invoice);
        return invoice;
    }

    public Invoice generateInvoice(String patientId, List<InvoiceItem> items, DiscountStrategy discountStrategy) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Invoice must contain at least one billable item.");
        }

        String invoiceId = String.format("INV-2026-%04d", invoiceCounter++);
        Invoice invoice = new Invoice(invoiceId, patientId, LocalDateTime.now());
        for (int i = 0; i < items.size(); i++) {
            invoice.addItem(items.get(i));
        }
        invoice.setDiscountStrategy(discountStrategy != null ? discountStrategy : new NoDiscountStrategy());
        invoices.add(invoice);
        return invoice;
    }

    public Payment recordPayment(String invoiceId, double amount, String method) {
        Invoice invoice = findInvoiceById(invoiceId);
        if ("PAID".equalsIgnoreCase(invoice.getStatus())) {
            throw new IllegalStateException("Invoice is already fully paid.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero.");
        }
        if (amount > invoice.getRemainingBalance()) {
            throw new IllegalArgumentException("Payment exceeds remaining balance of EGP " + invoice.getRemainingBalance());
        }

        Payment payment = new Payment("PAY-" + System.currentTimeMillis(), amount, method, LocalDateTime.now());
        invoice.addPayment(payment);
        return payment;
    }

    public List<Invoice> getInvoicesForPatient(String patientId) {
        List<Invoice> result = new ArrayList<>();
        for (int i = 0; i < invoices.size(); i++) {
            if (invoices.get(i).getPatientId().equalsIgnoreCase(patientId)) {
                result.add(invoices.get(i));
            }
        }
        return result;
    }

    public double getTotalRevenue() {
        double total = 0.0;
        for (int i = 0; i < invoices.size(); i++) {
            total += invoices.get(i).getAmountPaid();
        }
        return total;
    }

    public List<Invoice> getAllInvoices() {
        return new ArrayList<>(invoices);
    }

    public Invoice findInvoiceById(String invoiceId) {
        for (int i = 0; i < invoices.size(); i++) {
            if (invoices.get(i).getInvoiceId().equalsIgnoreCase(invoiceId)) {
                return invoices.get(i);
            }
        }
        throw new IllegalArgumentException("Invoice not found: " + invoiceId);
    }
}