package gr.aueb.dmst.constructors.elevator.hardware.sim;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.elevator.hardware.Motor;
import java.time.Duration;
import java.util.Objects;

/** A motor that simulates travel by waiting a fixed time per floor. */
public final class SimulatedMotor implements Motor {

    private final Duration timePerFloor;

    /**
     * Creates a simulated motor.
     *
     * @param timePerFloor how long travelling one floor takes
     * @throws IllegalArgumentException if the time is not positive
     */
    public SimulatedMotor(Duration timePerFloor) {
        this.timePerFloor = SimulatedTimes.requirePositive(timePerFloor, "timePerFloor");
    }

    @Override
    public void moveOneFloor(Direction direction) throws InterruptedException {
        Objects.requireNonNull(direction, "direction");
        if (direction == Direction.NONE) {
            throw new IllegalArgumentException("A move needs a direction");
        }
        Thread.sleep(timePerFloor);
    }
}