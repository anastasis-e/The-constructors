
package gr.aueb.dmst.constructors.central.registry;

import gr.aueb.dmst.constructors.common.ElevatorIds;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Keeps track of registered elevators and their latest known information.
 * It allows the central controller to find elevators and update their status.
 */
public class ElevatorRegistry {

    private final ConcurrentMap<String, ElevatorRegistration> elevators =
            new ConcurrentHashMap<>();

    /**
     * Registers an elevator or updates its existing registration.
     *
     * @param registration the elevator's registration details
     */
    public void register(ElevatorRegistration registration) {
        if (registration == null) {
            throw new IllegalArgumentException("Registration cannot be null");
        }

        elevators.put(registration.elevatorId(), registration);
    }

    /**
     * Finds an elevator by its ID.
     *
     * @param elevatorId the elevator's ID
     * @return the registration, or an empty Optional if it does not exist
     */
    public Optional<ElevatorRegistration> findById(String elevatorId) {
        ElevatorIds.requireValid(elevatorId);
        return Optional.ofNullable(elevators.get(elevatorId));
    }

    /**
     * Updates the status of an already registered elevator.
     * The elevator's URL remains unchanged.
     *
     * @param elevatorId the elevator's ID
     * @param status the elevator's latest status
     */
    public void updateStatus(String elevatorId, ElevatorInfo status) {
        ElevatorIds.requireValid(elevatorId);

        if (status == null) {
            throw new IllegalArgumentException("Status cannot be null");
        }

        elevators.compute(elevatorId, (id, registration) -> {
            if (registration == null) {
                throw new IllegalArgumentException(
                        "Elevator is not registered: " + id);
            }

            if (!status.elevatorId().equals(id)) {
                throw new IllegalArgumentException(
                        "Status belongs to another elevator: " + status.elevatorId());
            }

            return new ElevatorRegistration(id, registration.url(), status);
        });
    }

    /**
     * Returns a snapshot of all registered elevators.
     *
     * @return an unmodifiable list of registrations
     */
    public List<ElevatorRegistration> getAll() {
        return List.copyOf(elevators.values());
    }
}
