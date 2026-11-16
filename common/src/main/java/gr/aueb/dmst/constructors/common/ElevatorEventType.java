package gr.aueb.dmst.constructors.common;

/** Events an elevator reports to the evaluation subsystem. */
public enum ElevatorEventType {
    /** The elevator stopped at a floor. */
    ARRIVED,
    DOORS_OPENED,
    DOORS_CLOSED,
    /** The passenger of a request entered the elevator. */
    PASSENGER_BOARDED,
    /** The passenger of a request left the elevator at the destination. */
    PASSENGER_EXITED
}