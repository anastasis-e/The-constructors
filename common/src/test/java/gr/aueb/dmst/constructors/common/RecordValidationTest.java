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
    @Test
    void dispatchRequestRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new DispatchRequest(null, 1, 4));
        assertThrows(IllegalArgumentException.class, () -> new DispatchRequest(" ", 1, 4));
        assertThrows(IllegalArgumentException.class, () -> new DispatchRequest("r-1", 4, 4));
    }

    // The answer to a passenger needs a request id and a valid elevator letter.
    @Test
    void dispatchResponseRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new DispatchResponse("", "C"));
        assertThrows(IllegalArgumentException.class, () -> new DispatchResponse("r-1", "c"));
    }

    // The state of an elevator must have all its fields and a valid elevator letter.
    @Test
    void elevatorInfoRejectsMissingFields() {
        assertThrows(NullPointerException.class, () -> new ElevatorInfo("A", 0, 0,
                null, DoorStatus.CLOSED, List.of()));

        assertThrows(IllegalArgumentException.class, () -> new ElevatorInfo("a", 0, 0,
                Direction.NONE, DoorStatus.CLOSED, List.of()));
    }

    // Floors start at 0 (ground floor), so a negative floor is rejected.
    @Test
    void elevatorInfoRejectsNegativeFloors() {
        assertThrows(IllegalArgumentException.class, () -> new ElevatorInfo("A", -1, 0,
                Direction.NONE, DoorStatus.CLOSED, List.of()));

        assertThrows(IllegalArgumentException.class, () -> new ElevatorInfo("A", 0, -1,
                Direction.NONE, DoorStatus.CLOSED, List.of()));
    }

    // Once a state is created, changing the original list must not change the state.
    @Test
    void elevatorInfoKeepsItsOwnCopyOfTheStops() {
        List<Integer> stops = new ArrayList<>(List.of(5, 9));
        ElevatorInfo info = new ElevatorInfo("A", 2, 5, Direction.UP,
                DoorStatus.CLOSED, stops);

        stops.add(12);

        assertEquals(List.of(5, 9), info.nextStops());
    }

    // Passenger events need a request id, so evaluation knows which passenger it was.
    @Test
    void passengerEventsNeedRequestId() {
        assertThrows(IllegalArgumentException.class, () -> new ElevatorEvent("B",
                ElevatorEventType.PASSENGER_ENTERED, 3, null, NOW));

        assertDoesNotThrow(() -> new ElevatorEvent("B", ElevatorEventType.ARRIVED, 3, null, NOW));
    }
}
