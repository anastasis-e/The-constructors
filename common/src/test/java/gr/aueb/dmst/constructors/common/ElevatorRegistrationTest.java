package gr.aueb.dmst.constructors.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks the message an elevator sends to the central controller when it starts. */
class ElevatorRegistrationTest {

    // The start-up state of elevator A: floor 0, not moving, doors closed, no stops.
    private static final ElevatorInfo STATUS_A = new ElevatorInfo("A", 0, 0,
            Direction.NONE, DoorStatus.CLOSED, List.of(), ElevatorStatus.IDLE);

    private static final URI URL_A = URI.create("http://localhost:8101");

    // The address is written as plain text and the message comes back the same.
    @Test
    void roundTripsThroughJson() {
        ElevatorRegistration registration = new ElevatorRegistration("A", URL_A, STATUS_A);

        String json = Json.toJson(registration);

        assertTrue(json.contains("\"url\":\"http://localhost:8101\""), json);
        assertEquals(registration, Json.fromJson(json, ElevatorRegistration.class));
    }

    // Elevator B cannot register with the state of elevator A.
    @Test
    void rejectsStatusOfAnotherElevator() {
        assertThrows(IllegalArgumentException.class,
                () -> new ElevatorRegistration("B", URI.create("http://localhost:8102"), STATUS_A));
    }

    // The address and the state are required.
    @Test
    void rejectsMissingFields() {
        assertThrows(NullPointerException.class, () -> new ElevatorRegistration("A", null, STATUS_A));
        assertThrows(NullPointerException.class, () -> new ElevatorRegistration("A", URL_A, null));
    }
}