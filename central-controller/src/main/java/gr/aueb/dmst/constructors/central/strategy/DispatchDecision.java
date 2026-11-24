package gr.aueb.dmst.constructors.central.strategy;

import gr.aueb.dmst.constructors.common.ElevatorRegistration;

import java.util.Objects;

/**
 * The result of a dispatch strategy: the elevator chosen for a passenger
 * and how many seconds it is expected to need to reach the pickup floor.
 *
 * <p>The estimate comes from the same simulation that selected the
 * elevator. The central controller copies it into the
 * {@code estimatedArrivalSeconds} field of the response to
 * POST /api/v1/dispatch (see docs/interfaces.md).
 *
 * @param elevator the registration of the chosen elevator
 * @param estimatedArrivalSeconds seconds until the elevator reaches the
 *        passenger's pickup floor; never negative
 */
public record DispatchDecision(ElevatorRegistration elevator,
        int estimatedArrivalSeconds) {

    /** Rejects a missing elevator or a negative arrival estimate. */
    public DispatchDecision {
        Objects.requireNonNull(elevator, "elevator cannot be null");
        if (estimatedArrivalSeconds < 0) {
            throw new IllegalArgumentException(
                    "estimatedArrivalSeconds must be zero or greater: "
                            + estimatedArrivalSeconds);
        }
    }
}
