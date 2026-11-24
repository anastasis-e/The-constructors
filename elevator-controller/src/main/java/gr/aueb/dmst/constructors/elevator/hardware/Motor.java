package gr.aueb.dmst.constructors.elevator.hardware;

import gr.aueb.dmst.constructors.common.Direction;

/**
 * The interface to the elevator's motor.
 *
 * <p>The controller depends only on this interface, so a simulated motor can
 * later be replaced by real hardware without changing the control logic.
 */
public interface Motor {

    /**
     * Moves the car one floor and returns when it has arrived.
     *
     * @param direction {@link Direction#UP} or {@link Direction#DOWN}
     * @throws InterruptedException if the thread is interrupted while moving
     */
    void moveOneFloor(Direction direction) throws InterruptedException;
}
