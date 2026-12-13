package services;

import billing.DiscountStrategy;
import billing.Invoice;
import billing.InvoiceItem;
import billing.Payment;

import java.util.List;

public interface BillingOperations {

    Invoice generateVisitInvoice(
            String patientId,
            String doctorId,
            double medicationCharges,
            double extraTestCharges,
            DiscountStrategy discountStrategy
    );

    Invoice generateInvoice(
            String patientId,
            List<InvoiceItem> items,
            double discountAmount
    );

    Invoice generateInvoice(
            String patientId,
            List<InvoiceItem> items,
            DiscountStrategy discountStrategy
    );

    Payment recordPayment(
            String invoiceId,
            double amount,
            String method
    );

    List<Invoice> getInvoicesForPatient(
            String patientId
    );

    double getTotalRevenue();

    List<Invoice> getAllInvoices();

    Invoice findInvoiceById(String invoiceId);
}