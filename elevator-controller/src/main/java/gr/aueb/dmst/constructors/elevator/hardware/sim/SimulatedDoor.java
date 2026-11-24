package gr.aueb.dmst.constructors.elevator.hardware.sim;

import gr.aueb.dmst.constructors.elevator.hardware.Door;
import java.time.Duration;

/** Doors that simulate opening and closing by waiting a fixed time. */
public final class SimulatedDoor implements Door {

    private final Duration operationTime;

    /**
     * Creates simulated doors.
     *
     * @param operationTime how long opening or closing takes
     * @throws IllegalArgumentException if the time is not positive
     */
    public SimulatedDoor(Duration operationTime) {
        this.operationTime = SimulatedTimes.requirePositive(operationTime, "operationTime");
    }

    @Override
    public void open() throws InterruptedException {
        Thread.sleep(operationTime);
    }

    @Override
    public void close() throws InterruptedException {
        Thread.sleep(operationTime);
    }
}