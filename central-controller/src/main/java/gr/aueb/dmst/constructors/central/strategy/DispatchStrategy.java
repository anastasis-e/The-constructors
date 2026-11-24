package gr.aueb.dmst.constructors.central.strategy;

import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.ElevatorRequest;

import java.util.List;
import java.util.Optional;

/**
 * Defines how the Central Controller selects an elevator
 * to serve a passenger's request.
 */
public interface DispatchStrategy {

    /**
     * Selects the most suitable available elevator for a request.
     *
     * <p>The strategy only chooses; it never changes an elevator's
     * route. The destination command is sent separately through
     * POST /api/v1/elevators/{id}/destinations (see docs/interfaces.md).
     *
     * @param request the passenger's request
     * @param elevators the registered elevators to consider
     * @return the chosen elevator with its estimated arrival time at the
     *         pickup floor, or an empty Optional if no suitable
     *         elevator is available
     */
    Optional<DispatchDecision> selectElevator(
            ElevatorRequest request,
            List<ElevatorRegistration> elevators);
}
