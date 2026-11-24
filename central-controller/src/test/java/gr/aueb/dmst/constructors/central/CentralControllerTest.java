
package gr.aueb.dmst.constructors.central;

import gr.aueb.dmst.constructors.central.registry.ElevatorRegistry;
import gr.aueb.dmst.constructors.central.strategy.DispatchStrategy;
import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.ElevatorRequest;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests the CentralController's coordination between the
 * elevator registry and the dispatch strategy.
 */
class CentralControllerTest {

    private final ElevatorRegistry registry = new ElevatorRegistry();
    private final DispatchStrategy strategy = mock(DispatchStrategy.class);

    private final CentralController controller =
            new CentralController(registry, strategy);

    /**
     * Verifies that the controller returns the elevator
     * selected by the dispatch strategy.
     */
    @Test
    void selectElevatorReturnsSelectedElevator() throws Exception {
        ElevatorRegistration elevator = createElevator("A", 0);
        registry.register(elevator);

        ElevatorRequest request = new ElevatorRequest(0, 5);

        // Simulate the strategy selecting the registered elevator.
        when(strategy.selectElevator(request, List.of(elevator)))
                .thenReturn(Optional.of(elevator));

        Optional<ElevatorRegistration> result =
                controller.selectElevator(request);

        assertEquals(Optional.of(elevator), result);

        // Verify that the controller passed the request and registry contents
        // to the strategy.
        verify(strategy).selectElevator(request, List.of(elevator));
    }

    /**
     * Verifies that the controller returns an empty result
     * when the strategy cannot find a suitable elevator.
     */
    @Test
    void selectElevatorReturnsEmptyWhenNoElevatorIsAvailable() {
        ElevatorRequest request = new ElevatorRequest(0, 5);

        // Simulate a situation where no elevator can serve the request.
        when(strategy.selectElevator(request, List.of()))
                .thenReturn(Optional.empty());

        Optional<ElevatorRegistration> result =
                controller.selectElevator(request);

        assertTrue(result.isEmpty());
    }

    /**
     * Verifies that a missing passenger request is rejected
     * instead of being passed to the dispatch strategy.
     */
    @Test
    void selectElevatorRejectsNullRequest() {
        assertThrows(NullPointerException.class,
                () -> controller.selectElevator(null));

        // The strategy must not be called when the request is invalid.
        verifyNoInteractions(strategy);
    }

    /**
     * Verifies that the controller cannot be created
     * without an elevator registry.
     */
    @Test
    void constructorRejectsNullRegistry() {
        assertThrows(NullPointerException.class,
                () -> new CentralController(null, strategy));
    }

    /**
     * Verifies that the controller cannot be created
     * without a dispatch strategy.
     */
    @Test
    void constructorRejectsNullStrategy() {
        assertThrows(NullPointerException.class,
                () -> new CentralController(registry, null));
    }

    /**
     * Creates a sample registered elevator for the tests.
     *
     * @param id the elevator's identifier
     * @param floor the elevator's current floor
     * @return a valid elevator registration
     */
    private ElevatorRegistration createElevator(String id, int floor)
            throws Exception {

        ElevatorInfo info = new ElevatorInfo(
                id,
                floor,
                floor,
                Direction.NONE,
                DoorStatus.CLOSED,
                List.of());

        return new ElevatorRegistration(
                id,
                new URI("http://localhost:8101"),
                info);
    }
}
