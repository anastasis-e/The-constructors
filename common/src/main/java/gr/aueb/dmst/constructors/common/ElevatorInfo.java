package gr.aueb.dmst.constructors.common;

import java.util.List;
import java.util.Objects;

/** The current state of an elevator, sent to the central controller. */
public record ElevatorInfo(String elevatorId, int currentFloor, Direction direction,
        ElevatorStatus status, DoorStatus doorStatus, List<Integer> nextStops) {

    /** Rejects missing fields and copies the stops so nobody can change them later. */
    public ElevatorInfo {
        ElevatorIds.requireValid(elevatorId);
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(doorStatus, "doorStatus");
        nextStops = List.copyOf(nextStops);
    }
}