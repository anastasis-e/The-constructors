package gr.aueb.dmst.constructors.common;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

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
        assertThrows(IllegalArgumentException.class, () -> new DispatchResponse("", "C"));
        assertThrows(IllegalArgumentException.class, () -> new DispatchResponse("r-1", "c"));
    }

    @Test
    void elevatorInfoRejectsMissingFields() {
        assertThrows(NullPointerException.class, () -> new ElevatorInfo("A", 0, null,
                ElevatorStatus.IDLE, DoorStatus.CLOSED, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new ElevatorInfo("a", 0,
                Direction.NONE, ElevatorStatus.IDLE, DoorStatus.CLOSED, List.of()));
    }

    @Test
    void elevatorInfoKeepsItsOwnCopyOfTheStops() {
        List<Integer> stops = new ArrayList<>(List.of(5, 9));
        ElevatorInfo info = new ElevatorInfo("A", 2, Direction.UP,
                ElevatorStatus.MOVING, DoorStatus.CLOSED, stops);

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