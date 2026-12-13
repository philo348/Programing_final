package services;

import appointments.Appointment;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class QueueService {
    private Map<String, LinkedList<Appointment>> doctorQueues;
    private Map<String, String> appointmentTokens;
    private List<QueueObserver> observers;
    private int tokenCounter;

    public QueueService() {
        this.doctorQueues = new HashMap<>();
        this.appointmentTokens = new HashMap<>();
        this.observers = new ArrayList<>();
        this.tokenCounter = 1;
    }

    public void addObserver(QueueObserver observer) {
        observers.add(observer);
    }

    public void removeObserver(QueueObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers(String doctorId) {
        List<Appointment> snapshot = getWaitingQueue(doctorId);
        for (int i = 0; i < observers.size(); i++) {
            observers.get(i).onQueueUpdated(doctorId, snapshot);
        }
    }

    public String enqueuePatient(Appointment appointment) {
        return enqueuePatient(appointment, false);
    }

    public String enqueuePatient(Appointment appointment, boolean isUrgent) {
        String doctorId = appointment.getDoctorId();
        LinkedList<Appointment> queue = doctorQueues.get(doctorId);
        if (queue == null) {
            queue = new LinkedList<>();
            doctorQueues.put(doctorId, queue);
        }

        String token = String.format("A-%03d", tokenCounter++);
        appointmentTokens.put(appointment.getAppointmentId(), token);

        if (isUrgent) {
            queue.addFirst(appointment);
        } else {
            queue.addLast(appointment);
        }

        notifyObservers(doctorId);
        return token;
    }

    public Appointment callNextPatient(String doctorId) {
        LinkedList<Appointment> queue = doctorQueues.get(doctorId);
        if (queue == null || queue.isEmpty()) {
            return null;
        }
        Appointment next = queue.pollFirst();
        next.startConsultation();
        notifyObservers(doctorId);
        return next;
    }

    public void handleNoResponse(Appointment appointment, boolean markAsNoShow) {
        String doctorId = appointment.getDoctorId();
        LinkedList<Appointment> queue = doctorQueues.get(doctorId);
        if (queue != null) {
            queue.remove(appointment);
        }

        if (markAsNoShow) {
            appointment.markNoShow();
        } else if (queue != null) {
            int reinsertIndex = queue.isEmpty() ? 0 : 1;
            queue.add(reinsertIndex, appointment);
        }
        notifyObservers(doctorId);
    }

    public String getTokenForAppointment(String appointmentId) {
        return appointmentTokens.get(appointmentId);
    }

    public List<Appointment> getWaitingQueue(String doctorId) {
        LinkedList<Appointment> queue = doctorQueues.get(doctorId);
        if (queue == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(queue);
    }

    public int getQueuePosition(String doctorId, String appointmentId) {
        List<Appointment> list = getWaitingQueue(doctorId);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getAppointmentId().equals(appointmentId)) {
                return i + 1;
            }
        }
        return -1;
    }
}