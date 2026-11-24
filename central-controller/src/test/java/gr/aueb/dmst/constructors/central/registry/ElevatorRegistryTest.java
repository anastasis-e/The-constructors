package gr.aueb.dmst.constructors.central.registry;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.ElevatorStatus;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the elevator registry's registration, status and availability
 * management, including its maximum-capacity protection.
 */
class ElevatorRegistryTest {

    /**
     * Creates a simple elevator status for use in test registrations.
     *
     * @param id the elevator identifier
     * @param floor the elevator's current floor
     * @return an elevator status with closed doors and no scheduled stops
     */
    private ElevatorInfo createStatus(String id, int floor) {
        return new ElevatorInfo(
                id, floor, floor,
                Direction.NONE,
                DoorStatus.CLOSED,
                List.of()
        );
    }

    /**
     * Creates an elevator registration with the supplied identifier and URL.
     *
     * @param id the elevator identifier
     * @param url the elevator's HTTP address
     * @return the registration used by the test
     */
    private ElevatorRegistration createRegistration(String id, String url) {
        return new ElevatorRegistration(
                id,
                URI.create(url),
                createStatus(id, 0)
        );
    }

    // Registration and lookup tests

    /**
     * Verifies that a registered elevator can be retrieved by its identifier.
     */
    @Test
    void shouldRegisterAndFindElevator() {
        ElevatorRegistry registry = new ElevatorRegistry();
        ElevatorRegistration registration =
                createRegistration("A", "http://localhost:8101");

        registry.register(registration);

        assertEquals(Optional.of(registration), registry.findById("A"));
    }

    /**
     * Verifies that looking up an unknown elevator returns an empty result.
     */
    @Test
    void shouldReturnEmptyWhenElevatorDoesNotExist() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertTrue(registry.findById("A").isEmpty());
    }

    /**
     * Verifies that updating an elevator's status stores the latest information.
     */
    @Test
    void shouldUpdateExistingRegistration() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        ElevatorInfo newStatus = createStatus("A", 5);
        registry.updateStatus("A", newStatus);

        assertEquals(newStatus, registry.findById("A").orElseThrow().status());
    }

    /**
     * Verifies that changing the elevator's status does not overwrite
     * its registered communication URL.
     */
    @Test
    void shouldKeepUrlWhenUpdatingStatus() {
        ElevatorRegistry registry = new ElevatorRegistry();
        URI originalUrl = URI.create("http://localhost:8101");

        registry.register(createRegistration("A", originalUrl.toString()));
        registry.updateStatus("A", createStatus("A", 5));

        assertEquals(originalUrl, registry.findById("A").orElseThrow().url());
    }

    /**
     * Verifies that null registrations are rejected instead of being stored.
     */
    @Test
    void shouldRejectNullRegistration() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertThrows(IllegalArgumentException.class,
                () -> registry.register(null));
    }

    /**
     * Verifies that an elevator cannot be updated with a null status.
     */
    @Test
    void shouldRejectNullStatus() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        assertThrows(IllegalArgumentException.class,
                () -> registry.updateStatus("A", null));
    }

    /**
     * Verifies that status updates are rejected for unregistered elevators.
     */
    @Test
    void shouldRejectUpdatingUnregisteredElevator() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertThrows(IllegalArgumentException.class,
                () -> registry.updateStatus("A", createStatus("A", 5)));
    }

    /**
     * Verifies that an elevator cannot receive status information
     * belonging to a different elevator identifier.
     */
    @Test
    void shouldRejectStatusBelongingToAnotherElevator() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        assertThrows(IllegalArgumentException.class,
                () -> registry.updateStatus("A", createStatus("B", 5)));
    }

    /**
     * Verifies that invalid elevator identifiers are rejected during lookup.
     */
    @Test
    void shouldRejectInvalidElevatorId() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertThrows(IllegalArgumentException.class,
                () -> registry.findById("invalid"));
    }

    /**
     * Verifies that getAll returns every registered elevator.
     */
    @Test
    void shouldReturnAllRegisteredElevators() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));
        registry.register(createRegistration("B", "http://localhost:8102"));

        assertEquals(2, registry.getAll().size());
    }

    /**
     * Verifies that callers cannot modify the registry through the list
     * returned by getAll.
     */
    @Test
    void shouldReturnUnmodifiableList() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        assertThrows(UnsupportedOperationException.class,
                () -> registry.getAll().add(
                        createRegistration("B", "http://localhost:8102")));
    }

    /**
     * Verifies that registering an elevator with an existing identifier
     * replaces its registration instead of creating a duplicate.
     */
    @Test
    void shouldReplaceExistingRegistrationWithSameId() {
        ElevatorRegistry registry = new ElevatorRegistry();

        registry.register(createRegistration("A", "http://localhost:8101"));

        ElevatorRegistration updatedRegistration =
                createRegistration("A", "http://localhost:8201");

        registry.register(updatedRegistration);

        assertEquals(
                Optional.of(updatedRegistration),
                registry.findById("A")
        );

        assertEquals(1, registry.getAll().size());
    }

    // Availability tests

    /**
     * Verifies that a newly registered elevator starts in IDLE state.
     */
    @Test
    void shouldInitializeNewElevatorAsIdle() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        assertEquals(
                Optional.of(ElevatorStatus.IDLE),
                registry.getAvailability("A")
        );
    }

    /**
     * Verifies that the registry can mark an elevator as out of service.
     */
    @Test
    void shouldUpdateAvailabilityToOutOfService() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        registry.updateAvailability("A", ElevatorStatus.OUT_OF_SERVICE);

        assertEquals(
                Optional.of(ElevatorStatus.OUT_OF_SERVICE),
                registry.getAvailability("A")
        );
    }

    /**
     * Verifies that an out-of-service elevator is excluded from dispatch.
     */
    @Test
    void shouldMarkOutOfServiceElevatorAsUnavailable() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        registry.updateAvailability("A", ElevatorStatus.OUT_OF_SERVICE);

        assertFalse(registry.isAvailable("A"));
    }

    /**
     * Verifies that an elevator becomes available again after recovery.
     */
    @Test
    void shouldAllowElevatorAgainAfterRecovery() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        registry.updateAvailability("A", ElevatorStatus.OUT_OF_SERVICE);
        registry.updateAvailability("A", ElevatorStatus.IDLE);

        assertTrue(registry.isAvailable("A"));
    }

    /**
     * Verifies that an elevator can still receive new requests while moving.
     */
    @Test
    void shouldConsiderMovingElevatorAvailable() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        registry.updateAvailability("A", ElevatorStatus.MOVING);

        assertTrue(registry.isAvailable("A"));
    }

    /**
     * Verifies that updating movement information does not overwrite
     * the separately maintained operating availability.
     */
    @Test
    void shouldPreserveAvailabilityWhenUpdatingMovementStatus() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        registry.updateAvailability("A", ElevatorStatus.OUT_OF_SERVICE);
        registry.updateStatus("A", createStatus("A", 5));

        assertEquals(
                Optional.of(ElevatorStatus.OUT_OF_SERVICE),
                registry.getAvailability("A")
        );
    }

    /**
     * Verifies that null availability values are rejected.
     */
    @Test
    void shouldRejectNullAvailability() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        assertThrows(IllegalArgumentException.class,
                () -> registry.updateAvailability("A", null));
    }

    /**
     * Verifies that availability cannot be updated for an unknown elevator.
     */
    @Test
    void shouldRejectUpdatingAvailabilityOfUnregisteredElevator() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertThrows(IllegalArgumentException.class,
                () -> registry.updateAvailability("A", ElevatorStatus.IDLE));
    }

    /**
     * Verifies that an unknown elevator has no stored availability.
     */
    @Test
    void shouldReturnEmptyAvailabilityForUnknownElevator() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertTrue(registry.getAvailability("A").isEmpty());
    }

    /**
     * Verifies that an unknown elevator is not considered available.
     */
    @Test
    void shouldReturnFalseForUnknownElevatorAvailability() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertFalse(registry.isAvailable("A"));
    }

    /**
     * Verifies that re-registering an elevator does not reset its
     * existing operating availability.
     */
    @Test
    void shouldPreserveAvailabilityWhenReregisteringElevator() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        registry.updateAvailability("A", ElevatorStatus.OUT_OF_SERVICE);
        registry.register(createRegistration("A", "http://localhost:8201"));

        assertEquals(
                Optional.of(ElevatorStatus.OUT_OF_SERVICE),
                registry.getAvailability("A")
        );
    }

    // Registration capacity tests

    /**
     * Verifies that a new elevator can be registered when capacity is available.
     */
    @Test
    void shouldRegisterElevatorWithinCapacity() {
        ElevatorRegistry registry = new ElevatorRegistry();
        ElevatorRegistration registration =
                createRegistration("A", "http://localhost:8101");

        registry.register(registration, 2);

        assertEquals(Optional.of(registration), registry.findById("A"));
        assertEquals(1, registry.getAll().size());
    }

    /**
     * Verifies that a new elevator is rejected when the configured
     * maximum number of registrations has already been reached.
     */
    @Test
    void shouldRejectNewElevatorWhenCapacityIsReached() {
        ElevatorRegistry registry = new ElevatorRegistry();

        registry.register(
                createRegistration("A", "http://localhost:8101"), 1);

        assertThrows(
                IllegalArgumentException.class,
                () -> registry.register(
                        createRegistration("B", "http://localhost:8102"), 1)
        );

        assertEquals(1, registry.getAll().size());
        assertTrue(registry.findById("B").isEmpty());
    }

    /**
     * Verifies that an existing elevator can update its registration
     * even when the registry is already at maximum capacity.
     */
    @Test
    void shouldAllowUpdatingExistingElevatorWhenCapacityIsReached() {
        ElevatorRegistry registry = new ElevatorRegistry();

        registry.register(
                createRegistration("A", "http://localhost:8101"), 1);

        ElevatorRegistration updatedRegistration =
                createRegistration("A", "http://localhost:8201");

        registry.register(updatedRegistration, 1);

        assertEquals(
                Optional.of(updatedRegistration),
                registry.findById("A")
        );

        assertEquals(1, registry.getAll().size());
    }

    /**
     * Verifies that the capacity-aware registration method rejects null input.
     */
    @Test
    void shouldRejectNullRegistrationWhenCheckingCapacity() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertThrows(
                IllegalArgumentException.class,
                () -> registry.register(null, 2)
        );
    }

    /**
     * Verifies that zero or negative capacity values are rejected,
     * because a valid registry limit must be a positive number.
     */
    @Test
    void shouldRejectNonPositiveMaximumCapacity() {
        ElevatorRegistry registry = new ElevatorRegistry();

        ElevatorRegistration registration =
                createRegistration("A", "http://localhost:8101");

        assertThrows(
                IllegalArgumentException.class,
                () -> registry.register(registration, 0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> registry.register(registration, -1)
        );
    }

    /**
     * Verifies that simultaneous registration requests cannot exceed
     * the configured maximum capacity.
     *
     * All worker threads wait at a shared start signal. This makes them
     * attempt registration at approximately the same time, helping expose
     * race conditions in the capacity check.
     */
    @Test
    void shouldNotExceedCapacityDuringConcurrentRegistrations()
            throws Exception {

        ElevatorRegistry registry = new ElevatorRegistry();

        int maximumElevators = 2;
        int numberOfRequests = 10;

        ExecutorService executor =
                Executors.newFixedThreadPool(numberOfRequests);

        CountDownLatch ready = new CountDownLatch(numberOfRequests);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<Boolean>> results = new ArrayList<>();

        try {
            for (int i = 0; i < numberOfRequests; i++) {
                String elevatorId = String.valueOf((char) ('A' + i));

                ElevatorRegistration registration =
                        createRegistration(
                                elevatorId,
                                "http://localhost:" + (8101 + i));

                results.add(executor.submit(() -> {
                    ready.countDown();

                    // Wait until all registration requests are ready.
                    start.await();

                    try {
                        registry.register(registration, maximumElevators);
                        return true;
                    } catch (IllegalArgumentException exception) {
                        // Reaching capacity is an expected result for some requests.
                        return false;
                    }
                }));
            }

            // Make sure every worker is waiting before releasing them.
            assertTrue(ready.await(5, TimeUnit.SECONDS));

            // Release all registration attempts together.
            start.countDown();

            int successfulRegistrations = 0;

            for (Future<Boolean> result : results) {
                if (result.get(5, TimeUnit.SECONDS)) {
                    successfulRegistrations++;
                }
            }

            // Exactly two requests should succeed, and no extra elevator
            // should be added to the registry.
            assertEquals(maximumElevators, successfulRegistrations);
            assertEquals(maximumElevators, registry.getAll().size());

        } finally {
            // Always release waiting workers and stop the executor,
            // even if an assertion or a worker fails.
            start.countDown();
            executor.shutdownNow();
        }
    }
}
