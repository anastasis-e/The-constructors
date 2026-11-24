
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
     * Finds an available elevator for a passenger's request.
     *
     * @param request the passenger's request
     * @return the selected elevator, or an empty Optional
     *         if no suitable elevator is available
     */
    public Optional<ElevatorRegistration> selectElevator(
            ElevatorRequest request) {

        Objects.requireNonNull(request, "request cannot be null");

        List<ElevatorRegistration> registeredElevators =
                elevatorRegistry.getAll();

        return dispatchStrategy.selectElevator(
                request, registeredElevators);
    }
}
