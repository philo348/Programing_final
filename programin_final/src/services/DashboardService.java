package services;

import appointments.Appointment;
import java.time.LocalDate;
import java.util.*;

public class DashboardService {
    private final PatientService patients;
    private final QueueService queues;
    private final ReportService reports;
    private final List<String> recentActivities = new ArrayList<>();

    public DashboardService(PatientService patients, QueueService queues,
                            ReportService reports) {
        this.patients = patients;
        this.queues = queues;
        this.reports = reports;
    }

    public int getTotalRegisteredPatients() {
        return patients.searchPatients("").size();
    }

    public List<Appointment> getTodaysSchedule() {
        LocalDate today = LocalDate.now();
        List<Appointment> schedule = reports.appointmentsBetween(today, today);
        schedule.removeIf(a -> "CANCELLED".equals(a.getStatus()));
        schedule.sort(Comparator.comparing(Appointment::getDateTime));
        return schedule;
    }

    public int getTodaysAppointmentsCount() {
        return getTodaysSchedule().size();
    }

    public int getAwaitingCheckInCount() {
        int count = 0;
        for (Appointment a : getTodaysSchedule()) {
            if ("BOOKED".equals(a.getStatus())) count++;
        }
        return count;
    }

    public int getTotalWaitingQueueCount() {
        Set<String> doctors = new HashSet<>();
        for (Appointment a : reports.appointmentsBetween(LocalDate.MIN, LocalDate.MAX))
            doctors.add(a.getDoctorId());

        int count = 0;
        for (String id : doctors)
            count += queues.getWaitingQueue(id).size();
        return count;
    }

    public double getTodaysRevenue() {
        LocalDate today = LocalDate.now();
        return reports.getRevenueBetween(today, today);
    }

    public int getLowStockAlertCount(int threshold) {
        return reports.getLowStockReport(threshold).size();
    }

    public Map<LocalDate, Integer> getWeeklyAppointmentOverview(LocalDate weekStart) {
        Objects.requireNonNull(weekStart, "Week start required.");
        Map<LocalDate, Integer> counts = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) counts.put(weekStart.plusDays(i), 0);
        for (Appointment a : reports.appointmentsBetween(weekStart, weekStart.plusDays(6))) {
            if (!"CANCELLED".equals(a.getStatus()))
                counts.merge(a.getDateTime().toLocalDate(), 1, Integer::sum);
        }
        return counts;
    }

    public synchronized void logActivity(String message) {
        if (message == null || message.isBlank()) return;
        recentActivities.add(0, message.strip());
        if (recentActivities.size() > 20) recentActivities.remove(20);
    }

    public synchronized List<String> getRecentActivities(int limit) {
        if (limit < 0) throw new IllegalArgumentException("Negative activity limit.");
        return List.copyOf(recentActivities.subList(0, Math.min(limit, recentActivities.size())));
    }
}
