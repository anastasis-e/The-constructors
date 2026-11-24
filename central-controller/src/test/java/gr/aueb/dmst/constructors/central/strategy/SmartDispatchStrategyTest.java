
package gr.aueb.dmst.constructors.central.strategy;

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

/**
 * Tests the SmartDispatchStrategy's elevator selection,
 * route simulation, arrival estimates and input validation.
 */
class SmartDispatchStrategyTest {

    private final SmartDispatchStrategy strategy =
            new SmartDispatchStrategy();

    @Test
    void returnsEmptyWhenNoElevatorsAreAvailable() {

        ElevatorRequest request = new ElevatorRequest(2, 5);

        Optional<DispatchDecision> result =
                strategy.selectElevator(request, List.of());

        assertTrue(result.isEmpty());
    }

    @Test
    void selectsElevatorWithLowestCost() throws Exception {

        ElevatorRegistration nearElevator =
                createElevator("A", 0, DoorStatus.CLOSED, List.of());

        ElevatorRegistration farElevator =
                createElevator("B", 10, DoorStatus.CLOSED, List.of());

        ElevatorRequest request = new ElevatorRequest(1, 5);

        Optional<DispatchDecision> result =
                strategy.selectElevator(
                        request, List.of(farElevator, nearElevator));

        assertTrue(result.isPresent());
        assertEquals("A",
                result.orElseThrow().elevator().elevatorId());
    }

    @Test
    void returnsCorrectPickupArrivalTime() throws Exception {

        ElevatorRegistration elevator =
                createElevator("A", 0, DoorStatus.CLOSED, List.of());

        ElevatorRequest request = new ElevatorRequest(3, 7);

        Optional<DispatchDecision> result =
                strategy.selectElevator(request, List.of(elevator));

        assertTrue(result.isPresent());
        assertEquals(6,
                result.orElseThrow().estimatedArrivalSeconds());
    }

    @Test
    void existingPassengerDelayAffectsSelection() throws Exception {

        SmartDispatchStrategy weightedStrategy =
                new SmartDispatchStrategy(2, 5, 10.0);

        ElevatorRegistration elevatorWithExistingStops =
                createElevator(
                        "A", 0, DoorStatus.CLOSED, List.of(10));

        ElevatorRegistration elevatorWithoutStops =
                createElevator(
                        "B", 4, DoorStatus.CLOSED, List.of());

        // The new passenger exits at floor 8, before the old stop at 10.
        ElevatorRequest request = new ElevatorRequest(2, 8);

        Optional<DispatchDecision> result =
                weightedStrategy.selectElevator(
                        request,
                        List.of(elevatorWithExistingStops,
                                elevatorWithoutStops));

        assertTrue(result.isPresent());
        assertEquals("B",
                result.orElseThrow().elevator().elevatorId());
    }

    @Test
    void handlesRepeatedFloorsInTheRoute() throws Exception {

        ElevatorRegistration elevator =
                createElevator(
                        "A", 5, DoorStatus.CLOSED, List.of(7, 5));

        ElevatorRequest request = new ElevatorRequest(5, 6);

        Optional<DispatchDecision> result =
                strategy.selectElevator(request, List.of(elevator));

        assertTrue(result.isPresent());

        // The pickup is at the elevator's current floor.
        assertEquals(0,
                result.orElseThrow().estimatedArrivalSeconds());
    }

    @Test
    void breaksEqualCostByElevatorId() throws Exception {

        ElevatorRegistration elevatorB =
                createElevator("B", 0, DoorStatus.CLOSED, List.of());

        ElevatorRegistration elevatorA =
                createElevator("A", 0, DoorStatus.CLOSED, List.of());

        ElevatorRequest request = new ElevatorRequest(2, 5);

        Optional<DispatchDecision> result =
                strategy.selectElevator(
                        request, List.of(elevatorB, elevatorA));

        assertTrue(result.isPresent());
        assertEquals("A",
                result.orElseThrow().elevator().elevatorId());
    }

    @Test
    void accountsForOpenDoorsBeforeTravelling() throws Exception {

        ElevatorRegistration elevator =
                createElevator(
                        "A", 0, DoorStatus.OPEN, List.of(2));

        ElevatorRequest request = new ElevatorRequest(2, 5);

        Optional<DispatchDecision> result =
                strategy.selectElevator(request, List.of(elevator));

        assertTrue(result.isPresent());

        // Five seconds for the open doors, then four seconds of travel.
        assertEquals(9,
                result.orElseThrow().estimatedArrivalSeconds());
    }

    @Test
    void constructorRejectsNegativeSecondsPerFloor() {

        assertThrows(IllegalArgumentException.class,
                () -> new SmartDispatchStrategy(-1, 5, 0.5));
    }

    @Test
    void constructorRejectsNegativeSecondsPerStop() {

        assertThrows(IllegalArgumentException.class,
                () -> new SmartDispatchStrategy(2, -1, 0.5));
    }

    @Test
    void constructorRejectsNegativeDelayWeight() {

        assertThrows(IllegalArgumentException.class,
                () -> new SmartDispatchStrategy(2, 5, -0.5));
    }

    @Test
    void constructorRejectsNonFiniteDelayWeight() {

        assertThrows(IllegalArgumentException.class,
                () -> new SmartDispatchStrategy(
                        2, 5, Double.POSITIVE_INFINITY));

        assertThrows(IllegalArgumentException.class,
                () -> new SmartDispatchStrategy(
                        2, 5, Double.NaN));
    }

    @Test
    void constructorAcceptsZeroValues() {

        assertDoesNotThrow(
                () -> new SmartDispatchStrategy(0, 0, 0.0));
    }

    @Test
    void rejectsNullRequest() {

        assertThrows(NullPointerException.class,
                () -> strategy.selectElevator(null, List.of()));
    }

    @Test
    void rejectsNullElevatorList() {

        ElevatorRequest request = new ElevatorRequest(2, 5);

        assertThrows(NullPointerException.class,
                () -> strategy.selectElevator(request, null));
    }

    /**
     * Creates a valid elevator registration for the tests.
     *
     * @param id elevator identifier
     * @param floor current elevator floor
     * @param doorStatus current door state
     * @param stops scheduled stops in service order
     * @return a valid elevator registration
     */
    private ElevatorRegistration createElevator(
            String id,
            int floor,
            DoorStatus doorStatus,
            List<Integer> stops) throws Exception {

        int targetFloor = stops.isEmpty()
                ? floor
                : stops.get(0);

        Direction direction = stops.isEmpty()
                ? Direction.NONE
                : (targetFloor > floor
                        ? Direction.UP
                        : targetFloor < floor
                                ? Direction.DOWN
                                : Direction.NONE);

        ElevatorInfo info = new ElevatorInfo(
                id,
                floor,
                targetFloor,
                direction,
                doorStatus,
                stops);

        return new ElevatorRegistration(
                id,
                new URI("http://localhost:8101"),
                info);
    }
}
