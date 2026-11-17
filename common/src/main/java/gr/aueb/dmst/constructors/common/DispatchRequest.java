package gr.aueb.dmst.constructors.common;

/** A command from the central controller to one elevator: pick up a passenger and take them to a floor. */
public record DispatchRequest(String requestId, int pickupFloor, int destinationFloor) {

    /** Rejects a missing request id or a command whose two floors are the same. */
    public DispatchRequest {
        if (requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("requestId is required");
        }
        if (pickupFloor == destinationFloor) {
            throw new IllegalArgumentException("Destination is the same as the pickup floor: " + pickupFloor);
        }
    }
}