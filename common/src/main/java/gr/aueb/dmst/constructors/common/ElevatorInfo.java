package gr.aueb.dmst.constructors.common;

import java.util.List;
import java.util.Objects;

/**
 * The current state of an elevator, as in GET /api/v1/elevators/{id}/status
 * of docs/interfaces.md. The field status is our own extra field; the other
 * teams ignores it, because unknown fields are ignored when reading JSON.
 */
public record ElevatorInfo(String elevatorId, int currentFloor,
        int targetFloor, Direction direction, DoorStatus doorState,
        List<Integer> nextStops, ElevatorStatus status) {

    /** Rejects missing fields or negative floors and copies the stops. */
    public ElevatorInfo {
        ElevatorIds.requireValid(elevatorId);
        requireFloor(currentFloor, "currentFloor");
        requireFloor(targetFloor, "targetFloor");
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(doorState, "doorState");
        Objects.requireNonNull(status, "status");
        nextStops = List.copyOf(nextStops);
    }

    /** Floors start at 0 (ground floor), so a negative floor is an error. */
    private static void requireFloor(int floor, String name) {
        if (floor < 0) {
            throw new IllegalArgumentException(
                    name + " must be zero or greater: " + floor);
        }
    }
}