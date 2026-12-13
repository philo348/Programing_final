
package reception;

 
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public class QueueManager {
    private Map<String, Queue<Appointment>> doctorQueues;
    private List<QueueObserver> observers;

    public QueueManager() {
        this.doctorQueues = new HashMap<>();
        this.observers = new ArrayList<>();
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

    public void enqueuePatient(Appointment appointment) {
        String doctorId = appointment.getDoctorId();
        Queue<Appointment> queue = doctorQueues.get(doctorId);
        if (queue == null) {
            queue = new LinkedList<>();
            doctorQueues.put(doctorId, queue);
        }
        queue.offer(appointment);
        notifyObservers(doctorId);
    }

    public Appointment callNextPatient(String doctorId) {
        Queue<Appointment> queue = doctorQueues.get(doctorId);
        if (queue == null || queue.isEmpty()) {
            return null;
        }
        Appointment next = queue.poll();
        notifyObservers(doctorId);
        return next;
    }

    public List<Appointment> getWaitingQueue(String doctorId) {
        Queue<Appointment> queue = doctorQueues.get(doctorId);
        if (queue == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(queue);
    }

    public int getQueuePosition(String doctorId, String appointmentId) {
        List<Appointment> list = getWaitingQueue(doctorId);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getAppointmentId().equals(appointmentId)) {
                return i + 1; // 1-based position in line
            }
        }
        return -1;
    }
}