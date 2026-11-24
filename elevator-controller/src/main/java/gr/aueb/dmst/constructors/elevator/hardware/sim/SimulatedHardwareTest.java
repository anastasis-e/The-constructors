package gr.aueb.dmst.constructors.elevator.hardware.sim;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorStatus;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class SimulatedHardwareTest {

    private static final Duration ONE_MS = Duration.ofMillis(1);

    @Test
    void motorMovesInEitherDirection() {
        SimulatedMotor motor = new SimulatedMotor(ONE_MS);

        assertDoesNotThrow(() -> motor.moveOneFloor(Direction.UP));
        assertDoesNotThrow(() -> motor.moveOneFloor(Direction.DOWN));
    }

    @Test
    void motorNeedsADirection() {
        SimulatedMotor motor = new SimulatedMotor(ONE_MS);

        assertThrows(IllegalArgumentException.class, () -> motor.moveOneFloor(Direction.NONE));
    }

    @Test
    void doorOpensAndCloses() {
        SimulatedDoor door = new SimulatedDoor(ONE_MS);

        assertDoesNotThrow(door::open);
        assertDoesNotThrow(door::close);
    }

    @Test
    void timesMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new SimulatedMotor(Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new SimulatedDoor(Duration.ofMillis(-5)));
        assertThrows(NullPointerException.class, () -> new SimulatedMotor(null));
    }

    @Test
    void displayShowsStatusFloorAndNextStops() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ConsoleDisplay display = new ConsoleDisplay(new PrintStream(bytes, true, StandardCharsets.UTF_8));

        display.show(new ElevatorInfo("A", 4, Direction.DOWN, ElevatorStatus.MOVING,
                DoorStatus.CLOSED, List.of(2, 0)));

        assertEquals("Elevator A | floor 4 | DOWN | MOVING | doors CLOSED | next stops [2, 0]",
                bytes.toString(StandardCharsets.UTF_8).strip());
    }
}