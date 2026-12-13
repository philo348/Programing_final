package hospital.schedules;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class WorkingSchedule {

    private final List<WorkingShift> shifts;

    public WorkingSchedule() {
        this.shifts = new ArrayList<>();
    }

    public void addShift(WorkingShift shift) {

        if (shift == null) {
            throw new IllegalArgumentException(
                "Shift cannot be null"
            );
        }

        for (WorkingShift existing : shifts) {

            if (existing.overlaps(shift)) {

                throw new IllegalArgumentException(
                    "Working shifts cannot overlap"
                );
            }
        }

        shifts.add(shift);
    }

    public void removeShift(WorkingShift shift) {
        shifts.remove(shift);
    }

    public List<WorkingShift> getShifts() {
        return List.copyOf(shifts);
    }

    public boolean isWorkingAt(TimeSlot slot) {

        LocalDateTime start = slot.startTime();
        LocalDateTime end = slot.endTime();

        if (!start.toLocalDate().equals(end.toLocalDate())) {
            return false;
        }

        for (WorkingShift shift : shifts) {

            if (shift.day() == start.getDayOfWeek() &&
                shift.contains(start.toLocalTime(),
                               end.toLocalTime())) {

                return true;
            }
        }

        return false;
    }

    public List<TimeSlot> generateTimeSlots(
            LocalDate date, int appointmentDuration) {

        if (date == null || appointmentDuration <= 0) {

            throw new IllegalArgumentException(
                "Invalid date or appointment duration"
            );
        }

        List<TimeSlot> slots = new ArrayList<>();

        for (WorkingShift shift : shifts) {

            if (shift.day() == date.getDayOfWeek()) {

                LocalDateTime current =
                    date.atTime(shift.startTime());

                LocalDateTime end =
                    date.atTime(shift.endTime());

                while (Duration.between(current, end)
                               .toMinutes() >= appointmentDuration) {

                    LocalDateTime next =
                        current.plusMinutes(appointmentDuration);

                    slots.add(new TimeSlot(current, next));

                    current = next;
                }
            }
        }

        slots.sort(
            java.util.Comparator.comparing(TimeSlot::startTime)
        );

        return List.copyOf(slots);
    }
}