package gr.aueb.dmst.constructors.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Tests the StopPlanner rule for inserting a passenger's pickup and
 * destination into an elevator's ordered list of stops.
 *
 * <p>StopPlanner is shared code: the central controller uses it to simulate
 * a route and the elevator controller uses it to apply the route. These
 * tests therefore document the agreed rule for both subsystems. It does not
 * send or receive REST messages, but its input and output follow the
 * "currentFloor" and "nextStops" fields of GET /api/v1/elevators/{id}/status
 * in docs/interfaces.md.
 */
class StopPlannerTest {

    /**
     * Example from the algorithm document: the elevator is at floor 2,
     * going up with stops [5, 9], and a passenger wants 7 to 8.
     * Both floors fit on the way up, so nothing is added at the end.
     */
    @Test
    void insertsPickupAndDestinationOnTheWayUp() {
        List<Integer> result = StopPlanner.plan(2, List.of(5, 9), 7, 8);

        assertEquals(List.of(5, 7, 8, 9), result);
    }

    /**
     * Example from the algorithm document: an idle elevator with no stops
     * simply goes to the pickup and then to the destination.
     */
    @Test
    void emptyRouteGivesPickupThenDestination() {
        List<Integer> result = StopPlanner.plan(20, List.of(), 7, 8);

        assertEquals(List.of(7, 8), result);
    }

    /**
     * A stop that already exists on a suitable segment is reused,
     * so the elevator does not stop twice at floor 7.
     */
    @Test
    void existingPickupStopIsNotDuplicated() {
        List<Integer> result = StopPlanner.plan(2, List.of(5, 7, 9), 7, 8);

        assertEquals(List.of(5, 7, 8, 9), result);
    }

    /**
     * The elevator is going up but the passenger wants to go down, so no
     * segment suits them. Both floors are appended after the current route.
     */
    @Test
    void oppositeDirectionIsAppendedAtTheEnd() {
        List<Integer> result = StopPlanner.plan(2, List.of(9), 5, 3);

        assertEquals(List.of(9, 5, 3), result);
    }

    /**
     * The elevator is going down and the passenger also wants to go down,
     * so both floors are inserted on the way, before the last stop.
     */
    @Test
    void insertsOnTheWayDown() {
        List<Integer> result = StopPlanner.plan(10, List.of(3), 7, 5);

        assertEquals(List.of(7, 5, 3), result);
    }

    /**
     * The elevator is already at the pickup floor and has stops in the
     * passenger's direction, so the pickup becomes the first stop.
     * This is the rule the elevator controller team must agree with.
     */
    @Test
    void pickupAtCurrentFloorComesFirst() {
        List<Integer> result = StopPlanner.plan(2, List.of(5), 2, 4);

        assertEquals(List.of(2, 4, 5), result);
    }

    /**
     * If the last stop is already the pickup floor and no segment suits
     * the passenger, that stop is reused instead of adding it again.
     */
    @Test
    void lastStopIsReusedAsPickup() {
        List<Integer> result = StopPlanner.plan(2, List.of(5), 5, 3);

        assertEquals(List.of(5, 3), result);
    }

    /**
     * The destination must come after the pickup. Floor 8 is already an
     * earlier stop, but the passenger boards at 10 first, so floor 8 is
     * needed a second time, after the pickup.
     */
    @Test
    void destinationAlwaysComesAfterPickup() {
        List<Integer> result = StopPlanner.plan(2, List.of(8, 12), 10, 8);

        assertEquals(List.of(8, 12, 10, 8), result);
    }

    /**
     * The planner works on a copy: the list given by the caller must
     * stay exactly as it was.
     */
    @Test
    void doesNotModifyTheInputList() {
        List<Integer> stops = new ArrayList<>(List.of(5, 9));

        StopPlanner.plan(2, stops, 7, 8);

        assertEquals(List.of(5, 9), stops);
    }

    /**
     * The returned list cannot be changed by the caller, like the
     * nextStops list of ElevatorInfo.
     */
    @Test
    void resultIsUnmodifiable() {
        List<Integer> result = StopPlanner.plan(2, List.of(5, 9), 7, 8);

        assertThrows(UnsupportedOperationException.class,
                () -> result.add(1));
    }

    /** A passenger whose pickup and destination are the same is invalid. */
    @Test
    void rejectsSamePickupAndDestination() {
        assertThrows(IllegalArgumentException.class,
                () -> StopPlanner.plan(2, List.of(), 4, 4));
    }

    /** Floors start at 0, so a negative floor is rejected. */
    @Test
    void rejectsNegativeFloors() {
        assertThrows(IllegalArgumentException.class,
                () -> StopPlanner.plan(-1, List.of(), 1, 2));
        assertThrows(IllegalArgumentException.class,
                () -> StopPlanner.plan(0, List.of(), -1, 2));
        assertThrows(IllegalArgumentException.class,
                () -> StopPlanner.plan(0, List.of(), 1, -2));
    }

    /** A missing list of stops is a programming error and is rejected. */
    @Test
    void rejectsNullStops() {
        assertThrows(NullPointerException.class,
                () -> StopPlanner.plan(0, null, 1, 2));
    }
}
