package hospital.security;

import billing.DiscountStrategy;
import billing.Invoice;
import billing.InvoiceItem;
import billing.Payment;

import hospital.users.Accountant;
import hospital.users.Administrator;
import hospital.users.User;

import services.BillingOperations;
import services.UserService;

import java.util.List;

public class BillingProxy implements BillingOperations {

    private final BillingOperations realService;

    private final UserService userService;

    public BillingProxy(BillingOperations realService,
                        UserService userService) {

        this.realService = realService;

        this.userService = userService;
    }

    private void requireAccountant() {

        User currentUser = userService.getCurrentUser();

        if (!(currentUser instanceof Accountant)) {

            throw new SecurityException(
                    "Accountant privileges required."
            );
        }
    }

    private void requireReportAccess() {

        User currentUser = userService.getCurrentUser();

        if (!(currentUser instanceof Accountant) &&
            !(currentUser instanceof Administrator)) {

            throw new SecurityException(
                    "Unauthorized access to billing reports."
            );
        }
    }

    @Override
    public Invoice generateVisitInvoice(
            String patientId,
            String doctorId,
            double medicationCharges,
            double extraTestCharges,
            DiscountStrategy discountStrategy) {

        requireAccountant();

        return realService.generateVisitInvoice(
                patientId,
                doctorId,
                medicationCharges,
                extraTestCharges,
                discountStrategy
        );
    }

    @Override
    public Invoice generateInvoice(
            String patientId,
            List<InvoiceItem> items,
            double discountAmount) {

        requireAccountant();

        return realService.generateInvoice(
                patientId,
                items,
                discountAmount
        );
    }

    @Override
    public Invoice generateInvoice(
            String patientId,
            List<InvoiceItem> items,
            DiscountStrategy discountStrategy) {

        requireAccountant();

        return realService.generateInvoice(
                patientId,
                items,
                discountStrategy
        );
    }

    @Override
    public Payment recordPayment(
            String invoiceId,
            double amount,
            String method) {

        requireAccountant();

        return realService.recordPayment(
                invoiceId,
                amount,
                method
        );
    }

    @Override
    public List<Invoice> getInvoicesForPatient(
            String patientId) {

        requireAccountant();

        return realService.getInvoicesForPatient(patientId);
    }

    @Override
    public double getTotalRevenue() {

        requireReportAccess();

        return realService.getTotalRevenue();
    }

    @Override
    public List<Invoice> getAllInvoices() {

        requireReportAccess();

        return realService.getAllInvoices();
    }

    @Override
    public Invoice findInvoiceById(String invoiceId) {

        requireAccountant();

        return realService.findInvoiceById(invoiceId);
    }
}