
package gr.aueb.dmst.constructors.central.registry;

import gr.aueb.dmst.constructors.common.ElevatorIds;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.ElevatorStatus;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Keeps track of registered elevators, their latest information
 * and their operating availability.
 */
public class ElevatorRegistry {

    private final ConcurrentMap<String, ElevatorRegistration> elevators =
            new ConcurrentHashMap<>();

    /*
     * Stores the operating state separately from ElevatorInfo.
     * This avoids changing the shared REST/JSON interface.
     */
    private final ConcurrentMap<String, ElevatorStatus> availability =
            new ConcurrentHashMap<>();

    /**
     * Registers an elevator or updates its existing registration.
     *
     * A newly registered elevator starts in IDLE state.
     * Re-registering an existing elevator preserves its availability.
     *
     * @param registration the elevator's registration details
     */
    public synchronized void register(ElevatorRegistration registration) {
        if (registration == null) {
            throw new IllegalArgumentException(
                    "Registration cannot be null");
        }

        String elevatorId = registration.elevatorId();

        elevators.put(elevatorId, registration);

        // Initialize availability only if this is a new elevator.
        availability.putIfAbsent(elevatorId, ElevatorStatus.IDLE);
    }

    /**
     * Registers an elevator while enforcing the configured capacity.
     *
     * Existing elevators can update their registration even when
     * the maximum number of elevators has already been reached.
     *
     * The synchronized method makes the capacity check and registration
     * one atomic operation, preventing concurrent requests from exceeding
     * the configured maximum.
     *
     * @param registration the elevator's registration details
     * @param maximumElevators the maximum permitted number of elevators
     */
    public synchronized void register(
            ElevatorRegistration registration, int maximumElevators) {

        if (registration == null) {
            throw new IllegalArgumentException(
                    "Registration cannot be null");
        }

        if (maximumElevators < 1) {
            throw new IllegalArgumentException(
                    "Maximum number of elevators must be positive");
        }

        String elevatorId = registration.elevatorId();

        // Check capacity only when registering a new elevator.
        boolean isNewElevator = !elevators.containsKey(elevatorId);

        if (isNewElevator && elevators.size() >= maximumElevators) {
            throw new IllegalArgumentException(
                    "Maximum number of registered elevators reached");
        }

        // Register or update the elevator while preserving availability.
        register(registration);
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
     * Updates the movement information of an already registered elevator.
     * Its URL and operating availability remain unchanged.
     *
     * @param elevatorId the elevator's ID
     * @param status the elevator's latest movement information
     */
    public void updateStatus(String elevatorId, ElevatorInfo status) {
        ElevatorIds.requireValid(elevatorId);

        if (status == null) {
            throw new IllegalArgumentException(
                    "Status cannot be null");
        }

        elevators.compute(elevatorId, (id, registration) -> {
            if (registration == null) {
                throw new IllegalArgumentException(
                        "Elevator is not registered: " + id);
            }

            if (!status.elevatorId().equals(id)) {
                throw new IllegalArgumentException(
                        "Status belongs to another elevator: "
                                + status.elevatorId());
            }

            return new ElevatorRegistration(
                    id, registration.url(), status);
        });
    }

    /**
     * Updates the operating availability of a registered elevator.
     *
     * @param elevatorId the elevator's ID
     * @param status the new operating state
     */
    public void updateAvailability(
            String elevatorId, ElevatorStatus status) {

        ElevatorIds.requireValid(elevatorId);

        if (status == null) {
            throw new IllegalArgumentException(
                    "Availability status cannot be null");
        }

        if (!elevators.containsKey(elevatorId)) {
            throw new IllegalArgumentException(
                    "Elevator is not registered: " + elevatorId);
        }

        availability.put(elevatorId, status);
    }

    /**
     * Returns the operating availability of an elevator.
     *
     * @param elevatorId the elevator's ID
     * @return its operating state, or empty if it is not registered
     */
    public Optional<ElevatorStatus> getAvailability(String elevatorId) {
        ElevatorIds.requireValid(elevatorId);

        return Optional.ofNullable(availability.get(elevatorId));
    }

    /**
     * Checks whether an elevator can receive a new request.
     *
     * Both IDLE and MOVING elevators can be considered by the
     * dispatch strategy. Their suitability depends on their route.
     * OUT_OF_SERVICE elevators cannot receive new requests.
     *
     * @param elevatorId the elevator's ID
     * @return true if the elevator is registered and not out of service
     */
    public boolean isAvailable(String elevatorId) {
        return getAvailability(elevatorId)
                .map(status -> status != ElevatorStatus.OUT_OF_SERVICE)
                .orElse(false);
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
