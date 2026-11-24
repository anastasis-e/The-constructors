package gr.aueb.dmst.constructors.evaluation.metrics;

import gr.aueb.dmst.constructors.common.ElevatorEvent;
import gr.aueb.dmst.constructors.common.ElevatorEventType;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tracks passenger trips from passenger entry and exit events.
 */
public class TripTracker {

    /**
     * Represents a completed trip for a single passenger request.
     *
     * @param requestId request identifier
     * @param elevatorId elevator identifier
     * @param entered entry timestamp in UTC
     * @param exited exit timestamp in UTC
     */
    public record Trip(
            String requestId,
            String elevatorId,
            Instant entered,
            Instant exited
    ) {

        /**
         * Returns the duration from entry to exit.
         *
         * @return duration between entered and exited timestamps
         */
        public Duration travelTime() {
            return Duration.between(entered, exited);
        }
    }

    // Keeps the first entry event per requestId until exit arrives.
    private final Map<String, ElevatorEvent> activeEntries =
            new LinkedHashMap<>();

    // Stores completed trips in completion order.
    private final List<Trip> completed = new ArrayList<>();

    /**
     * Records a passenger entry or exit event and ignores other events.
     *
     * @param event elevator event to process
     */
    public synchronized void record(ElevatorEvent event) {
        if (event == null) {
            return;
        }
        ElevatorEventType type = event.type();
        if (type == ElevatorEventType.PASSENGER_ENTERED) {
            // Keep the first entry timestamp for the same requestId.
            activeEntries.putIfAbsent(event.requestId(), event);
        } else if (type == ElevatorEventType.PASSENGER_EXITED) {
            ElevatorEvent entry = activeEntries.remove(event.requestId());
            if (entry != null) {
                completed.add(new Trip(
                        event.requestId(),
                        event.elevatorId(),
                        entry.timestamp(),
                        event.timestamp()
                ));
            }
        }
    }

    /**
     * Returns an immutable list of completed trips.
     *
     * @return immutable list of completed trips
     */
    public synchronized List<Trip> completedTrips() {
        return List.copyOf(completed);
    }

    /**
     * Returns the count of passengers currently inside an elevator.
     *
     * @return number of active trips
     */
    public synchronized int activeTrips() {
        return activeEntries.size();
    }
}