package gr.aueb.dmst.constructors.elevator.model;

/**
 * Observer interface for receiving updates about elevator state changes.
 */
public interface ElevatorObserver {

    /**
     * Called when the elevator's state or floor changes.
     *
     * @param elevator the updated elevator instance
     */
    void onElevatorUpdated(Elevator elevator);
}
