package gr.aueb.dmst.constructors.common;

/** The central controller's answer to a passenger: which elevator to take. */
public record DispatchResponse(String requestId, String assignedElevator) {

    /** Rejects a missing request id or an invalid elevator letter. */
    public DispatchResponse {
        if (requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("requestId is required");
        }
        ElevatorIds.requireValid(assignedElevator);
    }
}