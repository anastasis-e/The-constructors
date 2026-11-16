package gr.aueb.dmst.constructors.common;

/** Operating state of an elevator. */
public enum ElevatorStatus {
    /** Stationary and available for new requests. */
    IDLE,
    /** Travelling between floors. */
    MOVING,
    /** Not available; the central controller must not assign requests to it. */
    OUT_OF_SERVICE
}