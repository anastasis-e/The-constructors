
package gr.aueb.dmst.constructors.central.registry;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.ElevatorStatus;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ElevatorRegistryTest {

    private ElevatorInfo createStatus(String id, int floor) {
        return new ElevatorInfo(
                id, floor, floor,
                Direction.NONE,
                DoorStatus.CLOSED,
                List.of()
        );
    }

    private ElevatorRegistration createRegistration(String id, String url) {
        return new ElevatorRegistration(
                id,
                URI.create(url),
                createStatus(id, 0)
        );
    }

    @Test
    void shouldRegisterAndFindElevator() {
        ElevatorRegistry registry = new ElevatorRegistry();
        ElevatorRegistration registration =
                createRegistration("A", "http://localhost:8101");

        registry.register(registration);

        assertEquals(Optional.of(registration), registry.findById("A"));
    }

    @Test
    void shouldReturnEmptyWhenElevatorDoesNotExist() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertTrue(registry.findById("A").isEmpty());
    }

    @Test
    void shouldUpdateExistingRegistration() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        ElevatorInfo newStatus = createStatus("A", 5);
        registry.updateStatus("A", newStatus);

        assertEquals(newStatus, registry.findById("A").orElseThrow().status());
    }

    @Test
    void shouldKeepUrlWhenUpdatingStatus() {
        ElevatorRegistry registry = new ElevatorRegistry();
        URI originalUrl = URI.create("http://localhost:8101");

        registry.register(createRegistration("A", originalUrl.toString()));
        registry.updateStatus("A", createStatus("A", 5));

        assertEquals(originalUrl, registry.findById("A").orElseThrow().url());
    }

    @Test
    void shouldRejectNullRegistration() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertThrows(IllegalArgumentException.class,
                () -> registry.register(null));
    }

    @Test
    void shouldRejectNullStatus() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        assertThrows(IllegalArgumentException.class,
                () -> registry.updateStatus("A", null));
    }

    @Test
    void shouldRejectUpdatingUnregisteredElevator() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertThrows(IllegalArgumentException.class,
                () -> registry.updateStatus("A", createStatus("A", 5)));
    }

    @Test
    void shouldRejectStatusBelongingToAnotherElevator() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        assertThrows(IllegalArgumentException.class,
                () -> registry.updateStatus("A", createStatus("B", 5)));
    }

    @Test
    void shouldRejectInvalidElevatorId() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertThrows(IllegalArgumentException.class,
                () -> registry.findById("invalid"));
    }

    @Test
    void shouldReturnAllRegisteredElevators() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));
        registry.register(createRegistration("B", "http://localhost:8102"));

        assertEquals(2, registry.getAll().size());
    }

    @Test
    void shouldReturnUnmodifiableList() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        assertThrows(UnsupportedOperationException.class,
                () -> registry.getAll().add(
                        createRegistration("B", "http://localhost:8102")));
    }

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

    @Test
    void shouldInitializeNewElevatorAsIdle() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        assertEquals(
                Optional.of(ElevatorStatus.IDLE),
                registry.getAvailability("A")
        );
    }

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

    @Test
    void shouldMarkOutOfServiceElevatorAsUnavailable() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        registry.updateAvailability("A", ElevatorStatus.OUT_OF_SERVICE);

        assertFalse(registry.isAvailable("A"));
    }

    @Test
    void shouldAllowElevatorAgainAfterRecovery() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        registry.updateAvailability("A", ElevatorStatus.OUT_OF_SERVICE);
        registry.updateAvailability("A", ElevatorStatus.IDLE);

        assertTrue(registry.isAvailable("A"));
    }

    @Test
    void shouldConsiderMovingElevatorAvailable() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        registry.updateAvailability("A", ElevatorStatus.MOVING);

        assertTrue(registry.isAvailable("A"));
    }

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

    @Test
    void shouldRejectNullAvailability() {
        ElevatorRegistry registry = new ElevatorRegistry();
        registry.register(createRegistration("A", "http://localhost:8101"));

        assertThrows(IllegalArgumentException.class,
                () -> registry.updateAvailability("A", null));
    }

    @Test
    void shouldRejectUpdatingAvailabilityOfUnregisteredElevator() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertThrows(IllegalArgumentException.class,
                () -> registry.updateAvailability("A", ElevatorStatus.IDLE));
    }

    @Test
    void shouldReturnEmptyAvailabilityForUnknownElevator() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertTrue(registry.getAvailability("A").isEmpty());
    }

    @Test
    void shouldReturnFalseForUnknownElevatorAvailability() {
        ElevatorRegistry registry = new ElevatorRegistry();

        assertFalse(registry.isAvailable("A"));
    }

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
}
