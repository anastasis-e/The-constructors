package gr.aueb.dmst.constructors.elevator.hardware;

import gr.aueb.dmst.constructors.common.ElevatorInfo;

/** The interface to the elevator's display. */
public interface Display {

    /**
     * Shows the elevator's state: status, current floor and next stops.
     *
     * @param info the state to show
     */
    void show(ElevatorInfo info);
}