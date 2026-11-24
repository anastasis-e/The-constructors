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
 */
class RecordValidationTest {

    private static final Instant NOW = Instant.parse("2026-11-25T10:15:30Z");

    @Test
    void requestRejectsSameFloor() {
        assertThrows(IllegalArgumentException.class, () -> new ElevatorRequest(3, 3));
    }

    @Test
    void dispatchRequestRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new DispatchRequest(null, 1, 4));
        assertThrows(IllegalArgumentException.class, () -> new DispatchRequest(" ", 1, 4));
        assertThrows(IllegalArgumentException.class, () -> new DispatchRequest("r-1", 4, 4));
    }

    @Test
    void dispatchResponseRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new DispatchResponse("", "C", 15));
        assertThrows(IllegalArgumentException.class,
                () -> new DispatchResponse("r-1", "c", 15));
        assertThrows(IllegalArgumentException.class,
                () -> new DispatchResponse("r-1", "C", -1));
    }

    @Test
    void dispatchResponseAcceptsZeroArrivalTime() {
        assertDoesNotThrow(() -> new DispatchResponse("r-1", "C", 0));
    }

    @Test
    void elevatorInfoRejectsMissingFields() {
        assertThrows(NullPointerException.class, () -> new ElevatorInfo("A", 0, 0,
                null, DoorStatus.CLOSED, List.of()));

        assertThrows(IllegalArgumentException.class, () -> new ElevatorInfo("a", 0, 0,
                Direction.NONE, DoorStatus.CLOSED, List.of()));
    }

    @Test
    void elevatorInfoRejectsNegativeFloors() {
        assertThrows(IllegalArgumentException.class, () -> new ElevatorInfo("A", -1, 0,
                Direction.NONE, DoorStatus.CLOSED, List.of()));

        assertThrows(IllegalArgumentException.class, () -> new ElevatorInfo("A", 0, -1,
                Direction.NONE, DoorStatus.CLOSED, List.of()));
    }

    @Test
    void elevatorInfoKeepsItsOwnCopyOfTheStops() {
        List<Integer> stops = new ArrayList<>(List.of(5, 9));
        ElevatorInfo info = new ElevatorInfo("A", 2, 5, Direction.UP,
                DoorStatus.CLOSED, stops);

        stops.add(12);

        assertEquals(List.of(5, 9), info.nextStops());
    }

    @Test
    void passengerEventsNeedRequestId() {
        assertThrows(IllegalArgumentException.class, () -> new ElevatorEvent("B",
                ElevatorEventType.PASSENGER_ENTERED, 3, null, NOW));

        assertDoesNotThrow(() -> new ElevatorEvent("B", ElevatorEventType.ARRIVED, 3, null, NOW));
    }
}
