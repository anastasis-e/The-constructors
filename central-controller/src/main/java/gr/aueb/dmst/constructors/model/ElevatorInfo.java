package gr.aueb.dmst.constructors.model;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DoorStatus;

import java.util.List;
import java.util.Objects;

/**
 * Represents the latest known state of an elevator
 * from the Central Controller's point of view.
 *
 * This model is used internally by the Central Controller
 * and does not replace the shared ElevatorInfo in common.
 */
public record ElevatorInfo(
        String elevatorId,
        int currentFloor,
        int targetFloor,
        Direction direction,
        DoorStatus doorState,
        List<Integer> nextStops) {

    /**
     * Validates the elevator information and protects
     * the list of next stops from external modifications.
     */
    public ElevatorInfo {
        Objects.requireNonNull(elevatorId, "elevatorId");
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(doorState, "doorState");
        Objects.requireNonNull(nextStops, "nextStops");

        // Elevator IDs must be one capital letter from A to T.
        if (!elevatorId.matches("[A-T]")) {
            throw new IllegalArgumentException(
                    "Elevator ID must be one capital letter from A to T.");
        }

        // Floors cannot have negative values.
        if (currentFloor < 0 || targetFloor < 0) {
            throw new IllegalArgumentException(
                    "Floor numbers cannot be negative.");
        }

        // Create an immutable copy of the scheduled stops.
        nextStops = List.copyOf(nextStops);

        // Every scheduled stop must be a non-negative floor.
        for (Integer stop : nextStops) {
            if (stop < 0) {
                throw new IllegalArgumentException(
                        "Stop floors cannot be negative.");
            }
        }

        // The target must be the next stop, or the current floor if idle.
        if (nextStops.isEmpty() && targetFloor != currentFloor) {
            throw new IllegalArgumentException(
                    "Target floor must equal current floor when there are no stops.");
        }

        if (!nextStops.isEmpty() && targetFloor != nextStops.get(0)) {
            throw new IllegalArgumentException(
                    "Target floor must be the first scheduled stop.");
        }
    }
}
