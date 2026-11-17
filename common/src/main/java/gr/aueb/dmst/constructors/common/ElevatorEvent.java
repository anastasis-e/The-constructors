package gr.aueb.dmst.constructors.common;

import java.time.Instant;
import java.util.Objects;

/** Something that happened in an elevator, sent to the evaluation subsystem. */
public record ElevatorEvent(String elevatorId, ElevatorEventType type, int floor,
        String requestId, // only for PASSENGER_ENTERED and PASSENGER_EXITED, otherwise null
        Instant timestamp) {

    /** Rejects missing fields and passenger events without a request id. */
    public ElevatorEvent {
        ElevatorIds.requireValid(elevatorId);
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(timestamp, "timestamp");
        boolean passengerEvent = type == ElevatorEventType.PASSENGER_ENTERED
                || type == ElevatorEventType.PASSENGER_EXITED;
        if (passengerEvent && (requestId == null || requestId.isBlank())) {
            throw new IllegalArgumentException(type + " needs a requestId");
        }
    }
}