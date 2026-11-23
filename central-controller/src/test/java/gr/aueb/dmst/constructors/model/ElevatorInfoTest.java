package gr.aueb.dmst.constructors.model;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DoorStatus;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ElevatorInfoTest {

    @Test
    void shouldCreateElevatorInfoWithNoStops() {
        ElevatorInfo info = new ElevatorInfo(
                "A", 0, 0,
                Direction.NONE,
                DoorStatus.CLOSED,
                List.of()
        );

        assertEquals("A", info.elevatorId());
        assertEquals(0, info.currentFloor());
        assertEquals(0, info.targetFloor());
        assertEquals(Direction.NONE, info.direction());
        assertEquals(DoorStatus.CLOSED, info.doorState());
        assertTrue(info.nextStops().isEmpty());
    }

    @Test
    void shouldCreateElevatorInfoWithScheduledStops() {
        ElevatorInfo info = new ElevatorInfo(
                "B", 2, 5,
                Direction.UP,
                DoorStatus.CLOSED,
                List.of(5, 8, 10)
        );

        assertEquals(5, info.targetFloor());
        assertEquals(List.of(5, 8, 10), info.nextStops());
    }

    @Test
    void shouldAcceptBoundaryElevatorIds() {
        assertDoesNotThrow(() -> new ElevatorInfo(
                "A", 0, 0, Direction.NONE,
                DoorStatus.CLOSED, List.of()
        ));

        assertDoesNotThrow(() -> new ElevatorInfo(
                "T", 0, 0, Direction.NONE,
                DoorStatus.CLOSED, List.of()
        ));
    }

    @Test
    void shouldRejectInvalidElevatorId() {
        assertThrows(IllegalArgumentException.class, () ->
                new ElevatorInfo(
                        "U", 0, 0, Direction.NONE,
                        DoorStatus.CLOSED, List.of()
                )
        );
    }

    @Test
    void shouldRejectNullRequiredFields() {
        assertThrows(NullPointerException.class, () ->
                new ElevatorInfo(
                        null, 0, 0, Direction.NONE,
                        DoorStatus.CLOSED, List.of()
                )
        );

        assertThrows(NullPointerException.class, () ->
                new ElevatorInfo(
                        "A", 0, 0, null,
                        DoorStatus.CLOSED, List.of()
                )
        );

        assertThrows(NullPointerException.class, () ->
                new ElevatorInfo(
                        "A", 0, 0, Direction.NONE,
                        null, List.of()
                )
        );

        assertThrows(NullPointerException.class, () ->
                new ElevatorInfo(
                        "A", 0, 0, Direction.NONE,
                        DoorStatus.CLOSED, null
                )
        );
    }

    @Test
    void shouldRejectNegativeFloors() {
        assertThrows(IllegalArgumentException.class, () ->
                new ElevatorInfo(
                        "A", -1, 0, Direction.NONE,
                        DoorStatus.CLOSED, List.of()
                )
        );

        assertThrows(IllegalArgumentException.class, () ->
                new ElevatorInfo(
                        "A", 0, -1, Direction.NONE,
                        DoorStatus.CLOSED, List.of()
                )
        );
    }

    @Test
    void shouldRejectNegativeScheduledStops() {
        assertThrows(IllegalArgumentException.class, () ->
                new ElevatorInfo(
                        "A", 2, 5, Direction.UP,
                        DoorStatus.CLOSED, List.of(5, -1)
                )
        );
    }

    @Test
    void shouldRejectTargetDifferentFromCurrentFloorWhenNoStops() {
        assertThrows(IllegalArgumentException.class, () ->
                new ElevatorInfo(
                        "A", 2, 5, Direction.NONE,
                        DoorStatus.CLOSED, List.of()
                )
        );
    }

    @Test
    void shouldRejectTargetDifferentFromFirstScheduledStop() {
        assertThrows(IllegalArgumentException.class, () ->
                new ElevatorInfo(
                        "A", 2, 8, Direction.UP,
                        DoorStatus.CLOSED, List.of(5, 8)
                )
        );
    }

    @Test
    void shouldProtectNextStopsFromExternalModification() {
        List<Integer> stops = new ArrayList<>(List.of(5, 8));

        ElevatorInfo info = new ElevatorInfo(
                "A", 2, 5, Direction.UP,
                DoorStatus.CLOSED, stops
        );

        stops.add(10);

        assertEquals(List.of(5, 8), info.nextStops());

        assertThrows(UnsupportedOperationException.class, () ->
                info.nextStops().add(12)
        );
    }

    @Test
    void shouldRejectNullElementInNextStops() {
        List<Integer> stops = new ArrayList<>();
        stops.add(5);
        stops.add(null);

        assertThrows(NullPointerException.class, () ->
                new ElevatorInfo(
                        "A", 2, 5, Direction.UP,
                        DoorStatus.CLOSED, stops
                )
        );
    }
}
