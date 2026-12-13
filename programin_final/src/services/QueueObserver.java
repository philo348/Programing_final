
package services;

import appointments.*;
import java.util.List;

public interface QueueObserver {
    void onQueueUpdated(String doctorId, List<Appointment> currentQueue);
}
