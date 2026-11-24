package gr.aueb.dmst.constructors.elevator.model;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorIds;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorStatus;
import java.util.List;
import java.util.Objects;

/**
 * The state of one elevator car: floor, direction, status and doors.
 *
 * <p>The class enforces the safety rules of an elevator: it never moves
 * with open doors, never opens its doors while moving and never leaves the
 * building. It is changed only by the controller's thread, but its methods
 * are synchronized so other threads (e.g. the REST server) read a
 * consistent state.
 */
public final class Elevator {

    private final String id;
    private final int lowestFloor;
    private final int highestFloor;
    private int currentFloor;
    private Direction direction = Direction.NONE;
    private ElevatorStatus status = ElevatorStatus.IDLE;
    private DoorStatus doorStatus = DoorStatus.CLOSED;

    /**
     * Creates an idle elevator with closed doors.
     *
     * @param id the elevator's letter
     * @param startFloor the floor it starts at
     * @param lowestFloor the lowest floor of the building
     * @param highestFloor the highest floor of the building
     * @throws IllegalArgumentException if the identifier is invalid, the building has
     *         fewer than two floors or the start floor is outside the building
     */
    public Elevator(String id, int startFloor, int lowestFloor, int highestFloor) {
        this.id = ElevatorIds.requireValid(id);
        if (lowestFloor >= highestFloor) {
            throw new IllegalArgumentException("The building needs at least two floors");
        }
        if (startFloor < lowestFloor || startFloor > highestFloor) {
            throw new IllegalArgumentException("Start floor " + startFloor + " is outside the building");
        }
        this.lowestFloor = lowestFloor;
        this.highestFloor = highestFloor;
        this.currentFloor = startFloor;
    }

    /**
     * Returns the elevator's letter.
     *
     * @return the letter, e.g. {@code "A"}
     */
    public String id() {
        return id;
    }

    /**
     * Returns the floor the elevator is at, or last passed while moving.
     *
     * @return the current floor
     */
    public synchronized int currentFloor() {
        return currentFloor;
    }

    /**
     * Returns the direction of travel.
     *
     * @return the direction, {@link Direction#NONE} when it has no destination
     */
    public synchronized Direction direction() {
        return direction;
    }

    /**
     * Returns the operating state.
     *
     * @return the status
     */
    public synchronized ElevatorStatus status() {
        return status;
    }

    /**
     * Returns the state of the doors.
     *
     * @return the door status
     */
    public synchronized DoorStatus doorStatus() {
        return doorStatus;
    }

    /**
     * Checks whether a floor exists in the building.
     *
     * @param floor the floor to check
     * @return {@code true} if the elevator can reach it
     */
    public boolean isValidFloor(int floor) {
        return floor >= lowestFloor && floor <= highestFloor;
    }

    /**
     * Starts moving one floor in the given direction.
     *
     * @param newDirection {@link Direction#UP} or {@link Direction#DOWN}
     * @throws IllegalArgumentException if the direction is {@link Direction#NONE}
     * @throws IllegalStateException if the doors are open or the move would leave the building
     */
    public synchronized void beginMove(Direction newDirection) {
        Objects.requireNonNull(newDirection, "direction");
        if (newDirection == Direction.NONE) {
            throw new IllegalArgumentException("A move needs a direction");
        }
        if (doorStatus == DoorStatus.OPEN) {
            throw new IllegalStateException("Cannot move with open doors");
        }
        if (!isValidFloor(currentFloor + step(newDirection))) {
            throw new IllegalStateException("Cannot move " + newDirection + " from floor " + currentFloor);
        }
        direction = newDirection;
        status = ElevatorStatus.MOVING;
    }

    /**
     * Records the arrival at the next floor after {@link #beginMove(Direction)}.
     *
     * @throws IllegalStateException if the elevator is not moving
     */
    public synchronized void completeMove() {
        if (status != ElevatorStatus.MOVING) {
            throw new IllegalStateException("The elevator is not moving");
        }
        currentFloor += step(direction);
    }

    /** Stops at the current floor. The direction is kept, so travel can continue. */
    public synchronized void stop() {
        status = ElevatorStatus.IDLE;
    }

    /** Clears the direction once there are no more stops. */
    public synchronized void clearDirection() {
        if (status == ElevatorStatus.MOVING) {
            throw new IllegalStateException("Stop the elevator before clearing its direction");
        }
        direction = Direction.NONE;
    }

    /**
     * Opens the doors.
     *
     * @throws IllegalStateException if the elevator is moving
     */
    public synchronized void openDoors() {
        if (status == ElevatorStatus.MOVING) {
            throw new IllegalStateException("Cannot open the doors while moving");
        }
        doorStatus = DoorStatus.OPEN;
    }

    /** Closes the doors. */
    public synchronized void closeDoors() {
        doorStatus = DoorStatus.CLOSED;
    }

    /**
     * Returns a snapshot of the state in the shared format of the REST interfaces.
     *
     * @param nextStops the floors still to be served, in service order
     * @return the snapshot
     */
    public synchronized ElevatorInfo toInfo(List<Integer> nextStops) {
        // The target is the next stop, or the current floor when there is none
        int targetFloor = nextStops.isEmpty() ? currentFloor : nextStops.get(0);
        return new ElevatorInfo(id, currentFloor, targetFloor, direction,
                doorStatus, nextStops);
    }

    private static int step(Direction direction) {
        return direction == Direction.UP ? 1 : -1;
    }
}
public synchronized int getCurrentFloor() {
    return currentFloor;
}

public synchronized void setCurrentFloor(int currentFloor) {
    this.currentFloor = currentFloor;
}
