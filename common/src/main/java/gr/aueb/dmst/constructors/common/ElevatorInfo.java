package gr.aueb.dmst.constructors.common;

import java.util.List;
import java.util.Objects;

/**
 * Represents the current state of an elevator, following
 * the shared REST interface defined in docs/interfaces.md.
 */
public record ElevatorInfo(String elevatorId, int currentFloor,
        int targetFloor, Direction direction, DoorStatus doorState,
        List<Integer> nextStops) {

    /** Validates the elevator information and copies the list of stops. */
    public ElevatorInfo {
        ElevatorIds.requireValid(elevatorId);
        requireFloor(currentFloor, "currentFloor");
        requireFloor(targetFloor, "targetFloor");
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(doorState, "doorState");
        nextStops = List.copyOf(nextStops);
    }

    /** Floors start at 0 (ground floor), so negative floors are invalid. */
    private static void requireFloor(int floor, String name) {
        if (floor < 0) {
            throw new IllegalArgumentException(
                    name + " must be zero or greater: " + floor);
        }
    }
}