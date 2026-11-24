
package gr.aueb.dmst.constructors.central;

import gr.aueb.dmst.constructors.central.registry.ElevatorRegistry;
import gr.aueb.dmst.constructors.central.strategy.DispatchStrategy;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.ElevatorRequest;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Coordinates passenger requests and elevator selection.
 * It uses the registry to find registered elevators and
 * a dispatch strategy to select the most suitable one.
 */
public class CentralController {

    private final ElevatorRegistry elevatorRegistry;
    private final DispatchStrategy dispatchStrategy;

    /**
     * Creates the central controller with its required components.
     *
     * @param elevatorRegistry stores the registered elevators
     * @param dispatchStrategy selects an elevator for each request
     */
    public CentralController(ElevatorRegistry elevatorRegistry,
            DispatchStrategy dispatchStrategy) {

        this.elevatorRegistry = Objects.requireNonNull(
                elevatorRegistry, "elevatorRegistry cannot be null");

        this.dispatchStrategy = Objects.requireNonNull(
                dispatchStrategy, "dispatchStrategy cannot be null");
    }

    /**
     * Finds the most suitable available elevator for a passenger's request.
     * Elevators that are out of service are excluded before selection.
     *
     * @param request the passenger's request
     * @return the selected elevator, or an empty Optional
     *         if no suitable elevator is available
     */
    public Optional<ElevatorRegistration> selectElevator(
            ElevatorRequest request) {

        Objects.requireNonNull(request, "request cannot be null");

        // Get all registered elevators that are not out of service.
        List<ElevatorRegistration> availableElevators =
                elevatorRegistry.getAll().stream()
                        .filter(elevator ->
                                elevatorRegistry.isAvailable(
                                        elevator.elevatorId()))
                        .toList();

        // Let the dispatch strategy choose the best candidate.
        return dispatchStrategy.selectElevator(
                request, availableElevators);
    }
}
