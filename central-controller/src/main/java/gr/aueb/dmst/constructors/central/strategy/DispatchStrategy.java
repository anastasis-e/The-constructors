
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
     * @param request the passenger's request
     * @param elevators the registered elevators to consider
     * @return the selected elevator, or an empty Optional
     *         if no suitable elevator is available
     */
    Optional<ElevatorRegistration> selectElevator(
            ElevatorRequest request,
            List<ElevatorRegistration> elevators);
}
