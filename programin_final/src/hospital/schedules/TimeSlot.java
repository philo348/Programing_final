package hospital.schedules;

import java.time.LocalDateTime;

public record TimeSlot(

    LocalDateTime startTime,
    LocalDateTime endTime

) {

    public TimeSlot {

        if (startTime == null || endTime == null) {

            throw new IllegalArgumentException(
                "Time slot cannot contain null values"
            );
        }

        if (!startTime.isBefore(endTime)) {

            throw new IllegalArgumentException(
                "Start time must be before end time"
            );
        }
    }

    public boolean overlaps(TimeSlot other) {

        return startTime.isBefore(other.endTime()) &&
               endTime.isAfter(other.startTime());
    }
}