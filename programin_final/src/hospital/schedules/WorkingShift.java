package hospital.schedules;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record WorkingShift(

    DayOfWeek day,
    LocalTime startTime,
    LocalTime endTime

) {

    public WorkingShift {

        if (day == null || startTime == null ||
            endTime == null) {

            throw new IllegalArgumentException(
                "Shift information cannot be null"
            );
        }

        if (!startTime.isBefore(endTime)) {

            throw new IllegalArgumentException(
                "Start time must be before end time"
            );
        }
    }

    public boolean overlaps(WorkingShift other) {

        return day == other.day() &&
               startTime.isBefore(other.endTime()) &&
               endTime.isAfter(other.startTime());
    }

    public boolean contains(LocalTime start, LocalTime end) {

        return start.isBefore(end) &&
               !start.isBefore(startTime) &&
               !end.isAfter(endTime);
    }
}