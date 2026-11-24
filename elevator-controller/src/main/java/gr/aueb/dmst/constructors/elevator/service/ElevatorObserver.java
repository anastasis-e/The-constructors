package gr.aueb.dmst.constructors.elevator.service;

import gr.aueb.dmst.constructors.common.ElevatorEvent;
import gr.aueb.dmst.constructors.common.ElevatorInfo;

/**
 * Receives what happens in an elevator (Observer pattern).
 *
 * <p>The controller does not know who listens: the central controller client
 * listens for state changes, the evaluation client for events and tests for
 * both. Both methods do nothing by default, so an observer implements only
 * what it needs.
 */
public interface ElevatorObserver {

    /**
     * Called after the elevator's state changed.
     *
     * @param info the new state
     */
    default void statusChanged(ElevatorInfo info) {
        // Not interested by default
    }

    /**
     * Called when something happened in the elevator.
     *
     * @param event what happened
     */
    default void eventOccurred(ElevatorEvent event) {
        // Not interested by default
    }
}