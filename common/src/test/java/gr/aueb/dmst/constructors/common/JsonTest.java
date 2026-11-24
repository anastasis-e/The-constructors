package gr.aueb.dmst.constructors.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Checks that every message turns into the JSON written in docs/interfaces.md
 * and back into the same object and that bad JSON is rejected.
 */
class JsonTest {

    // The request of a passenger: exact JSON text, then back to the same object.
    @Test
    void elevatorRequestRoundTrip() {
        ElevatorRequest request = new ElevatorRequest(3, 8);

        String json = Json.toJson(request);

        assertEquals("{\"sourceFloor\":3,\"destinationFloor\":8}", json);
        assertEquals(request, Json.fromJson(json, ElevatorRequest.class));
    }

    // The state of an elevator: field names follow docs/interfaces.md.
    @Test
    void elevatorInfoRoundTrip() {
        ElevatorInfo info = new ElevatorInfo("C", 4, 2, Direction.DOWN,
                DoorStatus.CLOSED, List.of(2, 0));

        String json = Json.toJson(info);

        assertTrue(json.contains("\"elevatorId\":\"C\""), json);
        assertTrue(json.contains("\"currentFloor\":4"), json);
        assertTrue(json.contains("\"targetFloor\":2"), json);
        assertTrue(json.contains("\"doorState\":\"CLOSED\""), json);
        assertTrue(json.contains("\"direction\":\"DOWN\""), json);
        assertTrue(json.contains("\"nextStops\":[2,0]"), json);
        assertFalse(json.contains("\"status\""), json);
        assertEquals(info, Json.fromJson(json, ElevatorInfo.class));
    }

    // The command to an elevator and the answer to the terminal survive the round trip.
    @Test
    void dispatchMessagesRoundTrip() {
        DispatchRequest command = new DispatchRequest("r-42", 3, 8);
        DispatchResponse answer = new DispatchResponse("r-42", "C");

        assertEquals(command, Json.fromJson(Json.toJson(command), DispatchRequest.class));
        assertEquals(answer, Json.fromJson(Json.toJson(answer), DispatchResponse.class));
    }

    // Times are written as readable text, not as a number.
    @Test
    void eventTimestampIsIsoText() {
        ElevatorEvent event = new ElevatorEvent("A", ElevatorEventType.PASSENGER_ENTERED, 3,
                "r-42", Instant.parse("2026-11-25T10:15:30Z"));

        String json = Json.toJson(event);

        assertTrue(json.contains("\"timestamp\":\"2026-11-25T10:15:30Z\""), json);
        assertEquals(event, Json.fromJson(json, ElevatorEvent.class));
    }

    // A field we do not know ("priority") is ignored instead of breaking the reading.
    @Test
    void unknownFieldsAreIgnored() {
        String json = "{\"sourceFloor\":1,\"destinationFloor\":5,\"priority\":\"high\"}";

        assertEquals(new ElevatorRequest(1, 5), Json.fromJson(json, ElevatorRequest.class));
    }

    // Text that is not JSON at all is rejected.
    @Test
    void invalidJsonIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> Json.fromJson("{not json", ElevatorRequest.class));
    }

    // Valid JSON with bad values is rejected by the record's own checks.
    @Test
    void jsonBreakingValidationIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> Json.fromJson("{\"sourceFloor\":2,\"destinationFloor\":2}", ElevatorRequest.class));

        assertThrows(IllegalArgumentException.class,
                () -> Json.fromJson("{\"requestId\":\"r-1\",\"assignedElevator\":\"AB\"}", DispatchResponse.class));
    }
}
