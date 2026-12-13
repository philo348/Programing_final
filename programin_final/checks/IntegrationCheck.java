import appointments.Appointment;
import billing.Invoice;
import hospital.departments.*;
import hospital.patients.*;
import hospital.schedules.*;
import hospital.users.*;
import pharmacy.model.MedicationBatch;
import pharmacy.service.Pharmacy;
import services.*;
import services.contracts.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;

// Test doubles only. Inventory CSV and patient history use the actual project code.
public class IntegrationCheck {
    static class Memory<T> implements Repository<T> {
        final List<T> data = new ArrayList<>();
        public List<T> findAll() { return List.copyOf(data); }
        public void save(T item) { data.add(item); }
        public void update(T item) { check(data.contains(item), "Unknown update"); }
    }

    record Line(String getMedicineName, int getQuantity) implements PrescriptionItem {}
    static class Rx implements Prescription {
        final String id;
        final List<Line> lines;
        String status = "PENDING";
        Rx(String id, Line... lines) { this.id = id; this.lines = List.of(lines); }
        public String getPrescriptionId() { return id; }
        public String getStatus() { return status; }
        public void setStatus(String value) { status = value; }
        public List<Line> getItems() { return lines; }
        public String asText() { return id + " " + lines; }
    }

    interface Action { void run() throws Exception; }
    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    static void rejects(Action action) throws Exception {
        try { action.run(); }
        catch (IllegalStateException | IllegalArgumentException | SecurityException expected) { return; }
        throw new AssertionError("Expected rejection");
    }

    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("hospital-integration");
        Path patientsDir = dir.resolve("patients");
        String csv = dir.resolve("inventory.csv").toString();
        LocalDate today = LocalDate.now();
        Memory<User> staff = new Memory<>();
        Memory<Patient> people = new Memory<>();
        Memory<Appointment> bookings = new Memory<>();
        staff.save(UserFactory.ADMINISTRATOR.createUser(1,"Admin","admin","test"));
        UserService users = new UserService(staff);
        PatientService patients = new PatientService(people,patientsDir);
        AppointmentService appointments = new AppointmentService(bookings,patients,users);
        QueueService queue = new QueueService();
        ReceptionService desk = new ReceptionService(patients,appointments,queue);
        Pharmacy stock = new Pharmacy(csv);
        PharmacyService pharmacy = new PharmacyService(stock);
        ConsultationService visits = new ConsultationService(patients,appointments,pharmacy,people,null);
        BillingService billing = new BillingService(users);

        users.login("admin","test");
        Department parent = (Department) users.getDepartments().get(0);
        SubDepartment child = new SubDepartment("Demo specialty");
        parent.addSubDepartment(child);
        WorkingSchedule schedule = new WorkingSchedule();
        schedule.addShift(new WorkingShift(today.getDayOfWeek(),LocalTime.of(9,0),LocalTime.of(13,0)));
        Doctor doctor = users.addDoctor(2,"Mona","mona","test",child,"Demo",schedule,30,new BigDecimal("500.25"));
        Patient p = desk.registerPatient("Omar","01000000000","Alexandria",LocalDate.of(2000,1,1),"Sara");
        String id = p.getId().toString();
        Patient sibling = desk.registerPatient("X","01000000000","X",today,"Y");
        check(!sibling.getId().equals(p.getId()),"Shared phone must preserve independent IDs");
        rejects(() -> desk.bookAppointment(id,"2",today.atTime(9,0)));
        users.activateDoctor("2");
        check(desk.getAvailableSlots("2",today).size()==8,"Wrong number of slots");
        Appointment a = desk.bookAppointmentByDepartment(id,parent.getName(),today.atTime(9,0));
        rejects(() -> desk.bookAppointment(id,"2",today.atTime(9,15)));
        rejects(() -> desk.bookAppointment(id,"2",today.atTime(13,0)));
        check(desk.getAvailableSlots("2",today).size()==7,"Booked slot exposed");
        check(desk.getWeeklySchedule("2",today).contains(a),"Weekly view");
        String aid = a.getAppointmentId();
        desk.rescheduleAppointment(aid,today.atTime(10,0));
        List<Integer> notifications = new ArrayList<>();
        queue.addObserver((key,list)->notifications.add(list.size()));
        desk.checkInPatient(aid,false);
        check(queue.callNextPatient("2")==a && notifications.equals(List.of(1,0)),"Queue");
        check(a.getStatus().equals("CHECKED_IN"), "Calling must not start the consultation");
        appointments.startConsultation(aid);
        Rx rx = new Rx("RX1",new Line("Demo",3));
        Visit visit = visits.completeConsultation(aid,"Vitals","Symptoms","Diagnosis","Notes",List.of("A","B"),rx);
        check(visit.doctorId()==doctor.getId() && visit.doctorName().equals("Mona"),"Visit attribution");
        check(visit.prescription().equals(rx.asText()) && pharmacy.getPendingPrescriptions().contains(rx),"Prescription handoff");
        check(a.getStatus().equals("COMPLETED"),"Appointment state");
        rejects(() -> desk.cancelAppointment(aid));
        desk.updatePatientDetails(id,"Edited","01100000000","Alexandria",LocalDate.of(2000,1,1),"Sara");
        Patient restored = Patient.load(patientsDir,p.getId());
        check(restored.getDetails().name().equals("Edited") && restored.getLatestVisit().equals(visit),"Patient reload");
        System.out.println("PASS registration, booking, department traversal, schedule, queue, consultation, patient reload");

        pharmacy.addBatch(new MedicationBatch("Demo",12,5,1,today.plusDays(40),20));
        pharmacy.addBatch(new MedicationBatch("Demo",10,2,1,today.plusDays(20),20));
        double cost = pharmacy.dispensePrescription("RX1",false);
        check(cost==32 && new Pharmacy(csv).checkAvailability("Demo")==4,"Expiry order, cost or CSV");
        rejects(() -> pharmacy.dispensePrescription("RX1",false));
        pharmacy.submitPrescription(new Rx("RX2",new Line("Demo",6)));
        rejects(() -> pharmacy.dispensePrescription("RX2",false));
        check(stock.checkAvailability("Demo")==4,"Rejected request changed stock");
        check(pharmacy.dispensePrescription("RX2",true)==48 && stock.checkAvailability("Demo")==0,"Partial dispensing");
        Invoice invoice = billing.generateVisitInvoice(id,"2",cost,0,null);
        check(invoice.getTotal()==532.25,"Invoice amount");
        billing.recordPayment(invoice.getInvoiceId(),100,"CASH");
        check(invoice.getStatus().equals("PARTIALLY_PAID"),"Partial payment");
        rejects(() -> billing.recordPayment(invoice.getInvoiceId(),500,"CASH"));
        billing.recordPayment(invoice.getInvoiceId(),432.25,"CASH");
        check(invoice.getStatus().equals("PAID") && billing.getTotalRevenue()==532.25,"Payment");
        System.out.println("PASS mixed batch pricing, stock reload, rejection, partial dispensing, invoices and payments");

        users.logout();
        rejects(() -> users.addDepartment("Anonymous"));
        users.login("admin","test");
        rejects(() -> users.login("admin","wrong"));
        rejects(() -> users.addDepartment("Stale login"));
        users.login("admin","test");
        rejects(() -> users.registerUser("ACCOUNTANT", 2,"X","another","x"));
        rejects(() -> users.registerUser("ACCOUNTANT", 5,"X"," MONA ","x"));
        users.registerUser("RECEPTIONIST",3,"Sam","sam","test");
        users.login("sam","test");
        rejects(() -> users.activateDoctor("2"));
        users.login("admin","test");
        Patient second = desk.registerPatient("Second","01200000000","X",today,"Y");
        desk.updatePatientDetails(second.getId().toString(),"Second","01100000000","X",today,"Y");
        check(Patient.load(patientsDir,second.getId()).getDetails().phone().equals("01100000000") && Patient.load(patientsDir,p.getId()).getDetails().name().equals("Edited"), "Shared phone edit");
        System.out.println("PASS anonymous, stale and non-admin sessions, duplicate identities and patient edits");

        rejects(() -> desk.bookAppointment(id,"2",today.atTime(11,15)));
        rejects(() -> desk.bookAppointmentByDepartment(id,parent.getName(),today.atTime(11,15)));
        Appointment b = desk.bookAppointment(id,"2",today.atTime(11,0));
        rejects(() -> desk.rescheduleAppointment(b.getAppointmentId(),today.atTime(11,15)));
        check(b.getDateTime().equals(today.atTime(11,0)),"Rejected reschedule moved appointment");
        desk.checkInPatient(b.getAppointmentId(),false);
        rejects(() -> appointments.completeAppointment(b.getAppointmentId()));
        check(queue.callNextPatient("2")==b,"Call patient");
        desk.handleNoResponse(b.getAppointmentId(),false);
        check(queue.callNextPatient("2")==b,"Requeue");
        desk.handleNoResponse(b.getAppointmentId(),true);
        check(b.getStatus().equals("NO_SHOW") && queue.callNextPatient("2")==null,"No-show");
        Appointment c = desk.bookAppointment(id,"2",today.atTime(11,0));
        Appointment e = desk.bookAppointment(id,"2",today.atTime(11,30));
        Appointment f = desk.bookAppointment(id,"2",today.atTime(12,0));
        desk.checkInPatient(c.getAppointmentId(),false);
        desk.checkInPatient(e.getAppointmentId(),true);
        desk.checkInPatient(f.getAppointmentId(),true);
        check(desk.getDoctorQueue("2").equals(List.of(e,f,c)),"Priority FIFO");
        desk.cancelAppointment(e.getAppointmentId());
        check(queue.callNextPatient("2")==f,"Cancelled patient still queued");
        System.out.println("PASS aligned bookings, rescheduling, priority order, requeue, cancellation and no-show");

        pharmacy.addBatch(new MedicationBatch("Test",1,4,1,today.plusDays(4),20));
        Rx repeat = new Rx("RX3",new Line("Test",3),new Line(" test ",3));
        pharmacy.submitPrescription(repeat);
        rejects(() -> pharmacy.dispensePrescription("RX3",false));
        check(stock.checkAvailability("Test")==4 && new Pharmacy(csv).checkAvailability("Test")==4 &&
                repeat.getStatus().equals("PENDING"),"Repeated line caused partial dispensing");
        check(pharmacy.dispensePrescription("RX3",true)==4 && repeat.getStatus().equals("PARTIALLY_DISPENSED"),"Partial retry");
        pharmacy.addBatch(new MedicationBatch("A",2,4,1,today.plusDays(7),20));
        pharmacy.addBatch(new MedicationBatch("B",3,4,1,today.plusDays(7),20));
        Rx multi = new Rx("RX4",new Line("A",2),new Line("B",1));
        pharmacy.submitPrescription(multi);
        var originalStorage = stock.getStorage();
        stock.setStorage(new pharmacy.storage.PharmacyStorage() {
            public ArrayList<MedicationBatch> load() { return new ArrayList<>(); }
            public void save(ArrayList<MedicationBatch> data) throws java.io.IOException {
                throw new java.io.IOException("Simulated write failure");
            }
        });
        try {
            pharmacy.dispensePrescription("RX4",false);
            throw new AssertionError("Failure swallowed");
        } catch (java.io.IOException expected) {
            check(expected.getMessage().equals("Simulated write failure"),"Wrong failure");
        } finally { stock.setStorage(originalStorage); }
        check(stock.checkAvailability("A")==4 && stock.checkAvailability("B")==4 &&
                multi.getStatus().equals("PENDING") && new Pharmacy(csv).checkAvailability("A")==4,"Rollback");
        check(pharmacy.dispensePrescription("RX4",false)==7 && new Pharmacy(csv).checkAvailability("B")==3,"Retry");
        System.out.println("PASS repeated prescription lines, simulated multi-item save failure and retry");

        rejects(() -> new billing.Payment("a",Double.NaN,"cash",LocalDateTime.now()));
        rejects(() -> new billing.InvoiceItem("fee",1,Double.POSITIVE_INFINITY));
        rejects(() -> invoice.setDiscount(10));
        rejects(() -> invoice.setDiscountStrategy(new billing.PercentageDiscountStrategy(10)));
        check(invoice.getStatus().equals("PAID") && invoice.getDiscount()==0,"Discount rollback");
        Invoice free = billing.generateInvoice(id,List.of(new billing.InvoiceItem("Fee",1,100)),100);
        check(free.getStatus().equals("PAID") && free.getRemainingBalance()==0,"Zero total");
        System.out.println("PASS invalid monetary values, discount after payment and zero-balance status");

        var executor = java.util.concurrent.Executors.newFixedThreadPool(2);
        var start = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.Callable<Integer> attempt = () -> {
            start.await();
            try { desk.bookAppointment(id,"2",today.atTime(12,30)); return 1; }
            catch (IllegalStateException conflict) { return 0; }
        };
        try {
            var first = executor.submit(attempt);
            var other = executor.submit(attempt);
            start.countDown();
            check(first.get()+other.get()==1,"Overlapping requests both booked");
        } finally { executor.shutdownNow(); }
        System.out.println("PASS two concurrent requests for one slot in a shared repository");

        Memory<Appointment> failing = new Memory<>() {
            @Override public void save(Appointment value) { throw new IllegalStateException("Save failed"); }
        };
        AppointmentService offline = new AppointmentService(failing, patients, users);
        try {
            offline.bookAppointmentByDepartment(id, parent.getName(), today.atTime(9,0));
            throw new AssertionError("Expected repository failure");
        } catch (IllegalStateException expected) {
            check("Save failed".equals(expected.getMessage()), "Repository failure masked as availability");
        }
        System.out.println("PASS department booking propagates repository failures");
    }
}
