package gr.aueb.dmst.constructors.elevator.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

class ElevatorTest {

    private static Elevator elevatorAt(int floor) {
        return new Elevator("A", floor, 0, 9);
    }

    @Test
    void startsIdleWithClosedDoors() {
        Elevator elevator = elevatorAt(3);

        assertEquals(3, elevator.currentFloor());
        assertEquals(Direction.NONE, elevator.direction());
        assertEquals(ElevatorStatus.IDLE, elevator.status());
        assertEquals(DoorStatus.CLOSED, elevator.doorStatus());
    }

    @Test
    void movesOneFloorInTwoSteps() {
        Elevator elevator = elevatorAt(3);

        elevator.beginMove(Direction.UP);
        assertEquals(ElevatorStatus.MOVING, elevator.status());
        assertEquals(3, elevator.currentFloor());

        elevator.completeMove();
        assertEquals(4, elevator.currentFloor());
        assertEquals(Direction.UP, elevator.direction());
    }

    @Test
    void movesDown() {
        Elevator elevator = elevatorAt(3);

        elevator.beginMove(Direction.DOWN);
        elevator.completeMove();

        assertEquals(2, elevator.currentFloor());
    }

    @Test
    void neverMovesWithOpenDoors() {
        Elevator elevator = elevatorAt(3);
        elevator.openDoors();

        assertThrows(IllegalStateException.class, () -> elevator.beginMove(Direction.UP));
    }

    @Test
    void neverOpensDoorsWhileMoving() {
        Elevator elevator = elevatorAt(3);
        elevator.beginMove(Direction.UP);

        assertThrows(IllegalStateException.class, elevator::openDoors);
    }

    @Test
    void neverLeavesTheBuilding() {
        assertThrows(IllegalStateException.class, () -> elevatorAt(9).beginMove(Direction.UP));
        assertThrows(IllegalStateException.class, () -> elevatorAt(0).beginMove(Direction.DOWN));
    }

    @Test
    void rejectsInvalidMoves() {
        Elevator elevator = elevatorAt(3);

        assertThrows(IllegalArgumentException.class, () -> elevator.beginMove(Direction.NONE));
        assertThrows(IllegalStateException.class, elevator::completeMove);
    }

    @Test
    void stopKeepsDirectionUntilCleared() {
        Elevator elevator = elevatorAt(3);
        elevator.beginMove(Direction.UP);
        elevator.completeMove();

        elevator.stop();
        assertEquals(ElevatorStatus.IDLE, elevator.status());
        assertEquals(Direction.UP, elevator.direction());

        elevator.clearDirection();
        assertEquals(Direction.NONE, elevator.direction());
    }

    @Test
    void cannotClearDirectionWhileMoving() {
        Elevator elevator = elevatorAt(3);
        elevator.beginMove(Direction.UP);

        assertThrows(IllegalStateException.class, elevator::clearDirection);
    }

    @Test
    void knowsTheFloorsOfTheBuilding() {
        Elevator elevator = elevatorAt(3);

        assertTrue(elevator.isValidFloor(0));
        assertTrue(elevator.isValidFloor(9));
        assertFalse(elevator.isValidFloor(-1));
        assertFalse(elevator.isValidFloor(10));
    }

    @Test
    void rejectsInvalidConstruction() {
        assertThrows(IllegalArgumentException.class, () -> new Elevator("A", 10, 0, 9));
        assertThrows(IllegalArgumentException.class, () -> new Elevator("A", 0, 5, 5));
        assertThrows(IllegalArgumentException.class, () -> new Elevator("AB", 0, 0, 9));
    }

    @Test
    void reportsItsStateInTheSharedFormat() {
        Elevator elevator = elevatorAt(3);
        elevator.openDoors();

        ElevatorInfo info = elevator.toInfo(List.of(5, 1));

        assertEquals(new ElevatorInfo("A", 3, Direction.NONE, ElevatorStatus.IDLE,
                DoorStatus.OPEN, List.of(5, 1)), info);
    }
}