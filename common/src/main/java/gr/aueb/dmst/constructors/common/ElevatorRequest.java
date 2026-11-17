package gr.aueb.dmst.constructors.common;

/** A passenger's request from a user terminal to the central controller. */
public record ElevatorRequest(int sourceFloor, int destinationFloor) {

    /** Rejects a request whose two floors are the same. */
    public ElevatorRequest {
        if (sourceFloor == destinationFloor) {
            throw new IllegalArgumentException("Destination is the same as the source floor: " + sourceFloor);
        }
    }
}