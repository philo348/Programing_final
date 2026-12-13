package hospital.storage;

import appointments.Appointment;

import billing.*;

import hospital.patients.Patient;
import hospital.security.BillingProxy;
import hospital.users.*;

import pharmacy.model.MedicationOrder;
import pharmacy.service.Pharmacy;

import services.*;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;

public final class Clinic implements AutoCloseable {
    private final SnapshotStore store;
    private final HospitalDataLoader staff;
    private long revision;
    private final Operations state;
    public final Repository<User> accounts;
    public final Repository<Appointment> bookings;
    public final UserService users;
    public final PatientService patients;
    public final AppointmentService appointments;
    public final ReceptionService desk;
    public final QueueService queue;
    public final Pharmacy stock;
    public final PharmacyService pharmacy;
    public final ConsultationService visits;
    public final BillingOperations billing;
    public final DashboardService dashboard;
    public final ReportService reports;

    public static Clinic open(Path dir) throws IOException {
        var store = new SnapshotStore(dir);
        try {
            store.restore();
            return new Clinic(store);
        } catch (IOException | RuntimeException ex) {
            store.close();
            throw ex;
        }
    }

    private Clinic(SnapshotStore store) throws IOException {
        this.store = store;
        staff = new HospitalDataLoader(store.work);
        var data = staff.load();
        revision = data.revision();
        accounts = new ListRepository<>(new ArrayList<>(data.users().values()));
        users =
                revision == 0
                        ? new UserService(accounts)
                        : new UserService(accounts, data.departments().values());
        Path directory = store.work.resolve("patients");
        var files = new PatientFile(directory);
        Repository<Patient> people = new ListRepository<>(new ArrayList<>());
        for (UUID id : files.ids()) people.save(files.load(id));
        patients = new PatientService(people, directory);
        state = Operations.read(store.work.resolve("operations.bin"));
        bookings = new ListRepository<>(state.appointments);
        appointments = new AppointmentService(bookings, patients, users);
        queue = state.queue;
        desk = new ReceptionService(patients, appointments, queue);
        stock = new Pharmacy(store.work.resolve("inventory.csv").toString());
        pharmacy = new PharmacyService(stock, state.orders, state.fills);
        pharmacy.useCatalog(state.catalog);
        billing = new BillingProxy(new BillingService(users, state.invoices), users);
        reports = new ReportService(billing, bookings, pharmacy, users);
        dashboard = new DashboardService(patients, queue, reports);
        state.activity.reversed().forEach(dashboard::logActivity);
        visits = new ConsultationService(patients, appointments, pharmacy, people, null);
    }

    public void initialize(String name, String username, String password) {
        if (!accounts.findAll().isEmpty()) throw new IllegalStateException("Already configured.");
        accounts.save(UserFactory.ADMINISTRATOR.createUser(1, name, username, password));
    }

    public List<Doctor> doctors() {
        return accounts.findAll().stream()
                .filter(Doctor.class::isInstance)
                .map(Doctor.class::cast)
                .toList();
    }

    public void start(Appointment a) {
        if (!queue.isCalled(a.getAppointmentId()))
            throw new IllegalStateException("Call the patient first.");
        appointments.startConsultation(a.getAppointmentId());
        queue.started(a.getAppointmentId());
    }

    public record Charge(String key, String patient, String description, double price) {}

    public List<Charge> charges() {
        var result = new ArrayList<Charge>();
        for (Appointment a : state.appointments) {
            String id = a.getAppointmentId();
            if ("COMPLETED".equals(a.getStatus()) && !state.billed.containsKey(id)) {
                var doc = users.findDoctorById(a.getDoctorId());
                result.add(
                        new Charge(
                                id,
                                a.getPatientId(),
                                id + " • Dr. " + doc.getName(),
                                state.fees.getOrDefault(
                                        id, doc.getConsultationFee().doubleValue())));
            }
        }
        for (var f : state.fills)
            if (!state.billed.containsKey(f.id())) {
                var order = (MedicationOrder) pharmacy.findPrescriptionById(f.orderId());
                result.add(
                        new Charge(
                                f.id(),
                                order.patientId,
                                f.orderId() + " • " + f.quantities(),
                                f.cost()));
            }
        return result;
    }

    public Invoice invoice(
            String patient,
            List<Charge> selected,
            List<InvoiceItem> extras,
            DiscountStrategy discount) {
        patients.findPatientById(patient);
        var lines = new ArrayList<>(extras);
        var available = charges();
        for (Charge c : selected) {
            if (!c.patient.equals(patient) || !available.remove(c))
                throw new IllegalArgumentException("Invalid or already invoiced charge.");
            lines.add(new InvoiceItem(c.description, 1, c.price));
        }
        Invoice invoice = billing.generateInvoice(patient, lines, discount);
        for (Charge c : selected) state.billed.put(c.key, invoice.getInvoiceId());
        return invoice;
    }

    public void save(String message) throws IOException {
        dashboard.logActivity(LocalTime.now().withSecond(0).withNano(0) + "   " + message);
        state.activity = dashboard.getRecentActivities(20);
        for (Appointment a : state.appointments)
            if ("COMPLETED".equals(a.getStatus()))
                state.fees.putIfAbsent(
                        a.getAppointmentId(),
                        users.findDoctorById(a.getDoctorId()).getConsultationFee().doubleValue());
        stock.getAllBatches().forEach(b -> state.catalog.add(b.getMedicationName()));
        stock.saveToFile();
        revision = staff.save(revision, accounts.findAll(), users.getDepartments());
        state.write(store.work.resolve("operations.bin"));
        store.commit();
    }

    public void close() throws IOException {
        store.close();
    }
}
