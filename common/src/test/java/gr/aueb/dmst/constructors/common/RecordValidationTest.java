package gr.aueb.dmst.constructors.common;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Checks that every record of the REST messages rejects bad data and accepts good data.
 * Each test calls a constructor with wrong values and expects it to throw an error,
 * so that a wrong message is stopped as soon as it is created or read from JSON.
 */
class RecordValidationTest {

    // A fixed time for the events, so the tests give the same result on every run.
    private static final Instant NOW = Instant.parse("2026-11-25T10:15:30Z");

    // A passenger cannot ask to go from a floor to the same floor.
    @Test
    void requestRejectsSameFloor() {
        assertThrows(IllegalArgumentException.class, () -> new ElevatorRequest(3, 3));
    }

    // A command to an elevator needs a request id and two different floors.
    // "r-1" is just an example id ("request number 1").
    @Test
    void dispatchRequestRejectsInvalidValues() {
        // Missing request id
        assertThrows(IllegalArgumentException.class, () -> new DispatchRequest(null, 1, 4));
        // Request id that is only a space
        assertThrows(IllegalArgumentException.class, () -> new DispatchRequest(" ", 1, 4));
        // Valid id, but pickup and destination are the same floor
        assertThrows(IllegalArgumentException.class, () -> new DispatchRequest("r-1", 4, 4));
    }

    // The answer to a passenger needs a request id and a valid elevator letter (A-Z).
    @Test
    void dispatchResponseRejectsInvalidValues() {
        // Empty request id
        assertThrows(IllegalArgumentException.class, () -> new DispatchResponse("", "C"));
        // Lowercase letter is not a valid elevator id
        assertThrows(IllegalArgumentException.class, () -> new DispatchResponse("r-1", "c"));
    }

    // The state of an elevator must have all its fields and a valid elevator letter.
    @Test
    void elevatorInfoRejectsMissingFields() {
        // Missing direction
        assertThrows(NullPointerException.class, () -> new ElevatorInfo("A", 0, 0,
                null, DoorStatus.CLOSED, List.of(), ElevatorStatus.IDLE));
        // Lowercase letter is not a valid elevator id
        assertThrows(IllegalArgumentException.class, () -> new ElevatorInfo("a", 0, 0,
                Direction.NONE, DoorStatus.CLOSED, List.of(), ElevatorStatus.IDLE));
    }

    // Floors start at 0 (ground floor), so a negative floor is rejected.
    @Test
    void elevatorInfoRejectsNegativeFloors() {
        // Negative current floor
        assertThrows(IllegalArgumentException.class, () -> new ElevatorInfo("A", -1, 0,
                Direction.NONE, DoorStatus.CLOSED, List.of(), ElevatorStatus.IDLE));
        // Negative target floor
        assertThrows(IllegalArgumentException.class, () -> new ElevatorInfo("A", 0, -1,
                Direction.NONE, DoorStatus.CLOSED, List.of(), ElevatorStatus.IDLE));
    }

    // Once a state is created, changing the original list must not change the state.
    @Test
    void elevatorInfoKeepsItsOwnCopyOfTheStops() {
        // Prepare: a list of stops and a state made from it
        List<Integer> stops = new ArrayList<>(List.of(5, 9));
        ElevatorInfo info = new ElevatorInfo("A", 2, 5, Direction.UP,
                DoorStatus.CLOSED, stops, ElevatorStatus.MOVING);

        // Act: change the original list afterwards
        stops.add(12);

        // Check: the state still has the stops it was created with
        assertEquals(List.of(5, 9), info.nextStops());
    }

    // Passenger events need a request id, so evaluation knows which passenger it was.
    // Other events, like ARRIVED, do not belong to one passenger and work without it.
    @Test
    void passengerEventsNeedRequestId() {
        // Passenger entered, but no request id: rejected
        assertThrows(IllegalArgumentException.class, () -> new ElevatorEvent("B",
                ElevatorEventType.PASSENGER_ENTERED, 3, null, NOW));
        // Elevator arrived, no request id needed: accepted
        assertDoesNotThrow(() -> new ElevatorEvent("B", ElevatorEventType.ARRIVED, 3, null, NOW));
    }
}