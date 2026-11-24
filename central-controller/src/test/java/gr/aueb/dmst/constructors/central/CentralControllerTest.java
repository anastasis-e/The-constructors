package gr.aueb.dmst.constructors.central;

import gr.aueb.dmst.constructors.central.registry.ElevatorRegistry;
import gr.aueb.dmst.constructors.central.strategy.DispatchDecision;
import gr.aueb.dmst.constructors.central.strategy.DispatchStrategy;
import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.ElevatorRequest;
import gr.aueb.dmst.constructors.common.ElevatorStatus;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests the CentralController's coordination between the
 * elevator registry and the dispatch strategy.
 *
 * <p>The controller returns a {@link DispatchDecision}, whose elevator and
 * estimated arrival time are later copied into the response of
 * POST /api/v1/dispatch (docs/interfaces.md). These tests do not use REST
 * themselves; they check that the decision of the strategy, including the
 * estimate, reaches the caller unchanged.
 */
class CentralControllerTest {

    private final ElevatorRegistry registry = new ElevatorRegistry();
    private final DispatchStrategy strategy = mock(DispatchStrategy.class);

    private final CentralController controller =
            new CentralController(registry, strategy);

    /**
     * Verifies that the controller returns the decision made by the
     * dispatch strategy, including the estimated arrival time that
     * will become "estimatedArrivalSeconds" in the dispatch response.
     */
    @Test
    void selectElevatorReturnsSelectedElevator() throws Exception {
        ElevatorRegistration elevator = createElevator("A", 0);
        registry.register(elevator);

        ElevatorRequest request = new ElevatorRequest(0, 5);
        DispatchDecision decision = new DispatchDecision(elevator, 15);

        // Simulate the strategy selecting the registered elevator.
        when(strategy.selectElevator(request, List.of(elevator)))
                .thenReturn(Optional.of(decision));

        Optional<DispatchDecision> result =
                controller.selectElevator(request);

        assertEquals(Optional.of(decision), result);
        // The estimate must travel unchanged to the caller.
        assertEquals(15, result.orElseThrow().estimatedArrivalSeconds());

        // Verify that the controller passed the request and registry contents
        // to the strategy.
        verify(strategy).selectElevator(request, List.of(elevator));
    }

    /**
     * Verifies that the controller returns an empty result
     * when the strategy cannot find a suitable elevator.
     * The server will turn this into 503 Service Unavailable.
     */
    @Test
    void selectElevatorReturnsEmptyWhenNoElevatorIsAvailable() {
        ElevatorRequest request = new ElevatorRequest(0, 5);

        // Simulate a situation where no elevator can serve the request.
        when(strategy.selectElevator(request, List.of()))
                .thenReturn(Optional.empty());

        Optional<DispatchDecision> result =
                controller.selectElevator(request);

        assertTrue(result.isEmpty());
    }

    /**
     * Verifies that an out-of-service elevator is excluded
     * before the dispatch strategy receives the candidates.
     */
    @Test
    void selectElevatorExcludesOutOfServiceElevators() throws Exception {
        ElevatorRegistration elevator = createElevator("A", 0);
        registry.register(elevator);

        registry.updateAvailability("A", ElevatorStatus.OUT_OF_SERVICE);

        ElevatorRequest request = new ElevatorRequest(0, 5);

        // The strategy receives an empty list because the only elevator
        // is out of service.
        when(strategy.selectElevator(request, List.of()))
                .thenReturn(Optional.empty());

        Optional<DispatchDecision> result =
                controller.selectElevator(request);

        assertTrue(result.isEmpty());

        verify(strategy).selectElevator(request, List.of());
    }

    /**
     * Verifies that a moving elevator is still considered
     * by the dispatch strategy.
     */
    @Test
    void selectElevatorIncludesMovingElevators() throws Exception {
        ElevatorRegistration elevator = createElevator("A", 0);
        registry.register(elevator);

        registry.updateAvailability("A", ElevatorStatus.MOVING);

        ElevatorRequest request = new ElevatorRequest(0, 5);
        DispatchDecision decision = new DispatchDecision(elevator, 15);

        // A moving elevator can still be considered if its route
        // is suitable for the passenger's request.
        when(strategy.selectElevator(request, List.of(elevator)))
                .thenReturn(Optional.of(decision));

        Optional<DispatchDecision> result =
                controller.selectElevator(request);

        assertEquals(Optional.of(decision), result);

        verify(strategy).selectElevator(request, List.of(elevator));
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
