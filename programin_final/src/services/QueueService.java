package services;

import appointments.Appointment;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class QueueService implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    private void readObject(java.io.ObjectInputStream in) throws java.io.IOException, ClassNotFoundException {
        in.defaultReadObject();
        observers = new ArrayList<>();
    }
    public boolean isCalled(String id) { return called.contains(id); }
    public boolean isUrgent(String id) { return urgent.contains(id); }
    public void started(String id) { called.remove(id); }
    private Map<String, LinkedList<Appointment>> doctorQueues;
    private Map<String, String> appointmentTokens;
    private transient List<QueueObserver> observers;
    private int tokenCounter;
    private final java.util.Set<String> urgent = new java.util.HashSet<>();
    private final java.util.Set<String> called = new java.util.HashSet<>();

    public QueueService() {
        this.doctorQueues = new HashMap<>();
        this.appointmentTokens = new HashMap<>();
        this.observers = new ArrayList<>();
        this.tokenCounter = 1;
    }

    public synchronized void addObserver(QueueObserver observer) {
        observers.add(observer);
    }

    public synchronized void removeObserver(QueueObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers(String doctorId) {
        List<Appointment> snapshot = getWaitingQueue(doctorId);
        for (int i = 0; i < observers.size(); i++) {
            observers.get(i).onQueueUpdated(doctorId, snapshot);
        }
    }

    public synchronized String enqueuePatient(Appointment appointment) {
        return enqueuePatient(appointment, false);
    }

    public synchronized String enqueuePatient(Appointment appointment, boolean isUrgent) {
        if (!"CHECKED_IN".equals(appointment.getStatus()))
            throw new IllegalStateException("Only checked-in patients can enter the queue.");
        if (appointmentTokens.containsKey(appointment.getAppointmentId()))
            throw new IllegalStateException("Appointment already has a token.");
        String doctorId = appointment.getDoctorId();
        LinkedList<Appointment> queue = doctorQueues.get(doctorId);
        if (queue == null) {
            queue = new LinkedList<>();
            doctorQueues.put(doctorId, queue);
        }

        String token = String.format("A-%03d", tokenCounter++);
        appointmentTokens.put(appointment.getAppointmentId(), token);

        if (isUrgent) {
            int position = 0;
            for (Appointment waiting : queue) {
                if (!urgent.contains(waiting.getAppointmentId())) break;
                position++;
            }
            queue.add(position, appointment);
            urgent.add(appointment.getAppointmentId());
        } else {
            queue.addLast(appointment);
        }

        notifyObservers(doctorId);
        return token;
    }

    public synchronized Appointment callNextPatient(String doctorId) {
        LinkedList<Appointment> queue = doctorQueues.get(doctorId);
        if (queue != null) queue.removeIf(a -> !"CHECKED_IN".equals(a.getStatus()));
        if (queue == null || queue.isEmpty()) {
            return null;
        }
        Appointment next = queue.pollFirst();
        // Calling is not a consultation. The doctor starts it only after a response.
        called.add(next.getAppointmentId());
        urgent.remove(next.getAppointmentId());
        notifyObservers(doctorId);
        return next;
    }

    public synchronized void handleNoResponse(Appointment appointment, boolean markAsNoShow) {
        String doctorId = appointment.getDoctorId();
        String id = appointment.getAppointmentId();
        if (!markAsNoShow && (!called.contains(id) || !"CHECKED_IN".equals(appointment.getStatus())))
            throw new IllegalStateException("Only a called, checked-in patient can be requeued.");
        if (markAsNoShow && !"NO_SHOW".equals(appointment.getStatus())) appointment.markNoShow();
        called.remove(id);
        urgent.remove(id);
        LinkedList<Appointment> queue = doctorQueues.get(doctorId);
        if (queue != null) {
            queue.removeIf(a -> id.equals(a.getAppointmentId()));
            if (!markAsNoShow) {
                int position = 0;
                for (Appointment waiting : queue) {
                    if (!urgent.contains(waiting.getAppointmentId())) break;
                    position++;
                }
                queue.add(Math.max(position, Math.min(1, queue.size())), appointment);
            }
        }
        notifyObservers(doctorId);
    }

    synchronized void removeCancelled(Appointment appointment) {
        String id = appointment.getAppointmentId();
        called.remove(id);
        urgent.remove(id);
        LinkedList<Appointment> queue = doctorQueues.get(appointment.getDoctorId());
        if (queue != null && queue.removeIf(a -> id.equals(a.getAppointmentId())))
            notifyObservers(appointment.getDoctorId());
    }

    public synchronized String getTokenForAppointment(String appointmentId) {
        return appointmentTokens.get(appointmentId);
    }

    public synchronized List<Appointment> getWaitingQueue(String doctorId) {
        LinkedList<Appointment> queue = doctorQueues.get(doctorId);
        if (queue == null) {
            return new ArrayList<>();
        }
        List<Appointment> waiting = new ArrayList<>();
        for (Appointment a : queue) if ("CHECKED_IN".equals(a.getStatus())) waiting.add(a);
        return waiting;
    }

    public synchronized int getQueuePosition(String doctorId, String appointmentId) {
        List<Appointment> list = getWaitingQueue(doctorId);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getAppointmentId().equals(appointmentId)) {
                return i + 1;
            }
        }
        return -1;
    }
}