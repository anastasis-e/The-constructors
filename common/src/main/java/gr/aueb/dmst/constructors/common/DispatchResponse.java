package gr.aueb.dmst.constructors.common;

/**
 * The central controller's answer to a passenger:
 * which elevator to take and how long it is expected to take to arrive.
 */
public record DispatchResponse(String requestId, String assignedElevator,
        int estimatedArrivalSeconds) {

    /** Validates the request id, elevator id and estimated arrival time. */
    public DispatchResponse {
        if (requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("requestId is required");
        }
        ElevatorIds.requireValid(assignedElevator);

        if (estimatedArrivalSeconds < 0) {
            throw new IllegalArgumentException(
                    "estimatedArrivalSeconds must be zero or greater");
        }
    }
}
