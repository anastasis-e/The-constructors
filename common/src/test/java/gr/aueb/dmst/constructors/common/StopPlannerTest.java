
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
 * a route and the elevator controller uses it to apply the route.
 */
class StopPlannerTest {

    @Test
    void insertsPickupAndDestinationOnTheWayUp() {
        List<Integer> result = StopPlanner.plan(2, List.of(5, 9), 7, 8);

        assertEquals(List.of(5, 7, 8, 9), result);
    }

    @Test
    void emptyRouteGivesPickupThenDestination() {
        List<Integer> result = StopPlanner.plan(20, List.of(), 7, 8);

        assertEquals(List.of(7, 8), result);
    }

    @Test
    void existingPickupStopIsNotDuplicated() {
        List<Integer> result = StopPlanner.plan(2, List.of(5, 7, 9), 7, 8);

        assertEquals(List.of(5, 7, 8, 9), result);
    }

    @Test
    void oppositeDirectionIsAppendedAtTheEnd() {
        List<Integer> result = StopPlanner.plan(2, List.of(9), 5, 3);

        assertEquals(List.of(9, 5, 3), result);
    }

    @Test
    void insertsOnTheWayDown() {
        List<Integer> result = StopPlanner.plan(10, List.of(3), 7, 5);

        assertEquals(List.of(7, 5, 3), result);
    }

    @Test
    void pickupAtCurrentFloorComesFirst() {
        List<Integer> result = StopPlanner.plan(2, List.of(5), 2, 4);

        assertEquals(List.of(2, 4, 5), result);
    }

    @Test
    void lastStopIsReusedAsPickup() {
        List<Integer> result = StopPlanner.plan(2, List.of(5), 5, 3);

        assertEquals(List.of(5, 3), result);
    }

    @Test
    void destinationAlwaysComesAfterPickup() {
        List<Integer> result = StopPlanner.plan(2, List.of(8, 12), 10, 8);

        assertEquals(List.of(8, 12, 10, 8), result);
    }

    @Test
    void doesNotModifyTheInputList() {
        List<Integer> stops = new ArrayList<>(List.of(5, 9));

        StopPlanner.plan(2, stops, 7, 8);

        assertEquals(List.of(5, 9), stops);
    }

    @Test
    void resultIsUnmodifiable() {
        List<Integer> result = StopPlanner.plan(2, List.of(5, 9), 7, 8);

        assertThrows(UnsupportedOperationException.class,
                () -> result.add(1));
    }

    @Test
    void rejectsSamePickupAndDestination() {
        assertThrows(IllegalArgumentException.class,
                () -> StopPlanner.plan(2, List.of(), 4, 4));
    }

    @Test
    void rejectsNegativeFloors() {
        assertThrows(IllegalArgumentException.class,
                () -> StopPlanner.plan(-1, List.of(), 1, 2));
        assertThrows(IllegalArgumentException.class,
                () -> StopPlanner.plan(0, List.of(), -1, 2));
        assertThrows(IllegalArgumentException.class,
                () -> StopPlanner.plan(0, List.of(), 1, -2));
    }

    @Test
    void rejectsNullStops() {
        assertThrows(NullPointerException.class,
                () -> StopPlanner.plan(0, null, 1, 2));
    }

    /**
     * The pickup floor already appears in the old route, but the passenger
     * must board at its second occurrence, after the existing stops.
     */
    @Test
    void identifiesCorrectPickupWhenFloorAppearsTwice() {
        StopPlanner.PlanResult result = StopPlanner.planDetailed(
                10, List.of(7, 5), 7, 8);

        assertEquals(List.of(7, 5, 7, 8), result.stops());
        assertEquals(2, result.pickupIndex());
        assertEquals(3, result.destinationIndex());
    }

    /**
     * The destination already appears before the pickup in the old route.
     * The planner must add another occurrence after the pickup.
     */
    @Test
    void identifiesCorrectDestinationWhenFloorAppearsTwice() {
        StopPlanner.PlanResult result = StopPlanner.planDetailed(
                2, List.of(8, 12), 10, 8);

        assertEquals(List.of(8, 12, 10, 8), result.stops());
        assertEquals(2, result.pickupIndex());
        assertEquals(3, result.destinationIndex());
    }

    /**
     * When existing stops are reused, the result must identify their
     * actual positions rather than adding unnecessary duplicates.
     */
    @Test
    void identifiesIndicesWhenExistingStopsAreReused() {
        StopPlanner.PlanResult result = StopPlanner.planDetailed(
                2, List.of(5, 7, 9), 7, 8);

        assertEquals(List.of(5, 7, 8, 9), result.stops());
        assertEquals(1, result.pickupIndex());
        assertEquals(2, result.destinationIndex());
    }

    /**
     * The original plan() method must continue to return the same route
     * as planDetailed(), preserving compatibility with existing code.
     */
    @Test
    void oldPlanMethodRemainsCompatible() {
        List<Integer> oldResult = StopPlanner.plan(
                10, List.of(7, 5), 7, 8);

        StopPlanner.PlanResult detailedResult = StopPlanner.planDetailed(
                10, List.of(7, 5), 7, 8);

        assertEquals(detailedResult.stops(), oldResult);
    }

    /**
     * Original stops must keep their correct positions when new stops
     * are inserted before them.
     */
    @Test
    void tracksOriginalStopsWhenNewStopsAreInsertedBeforeThem() {
        StopPlanner.PlanResult result = StopPlanner.planDetailed(
                2, List.of(5, 9), 3, 4);

        assertEquals(List.of(3, 4, 5, 9), result.stops());
        assertEquals(List.of(2, 3), result.originalStopIndices());
    }

    /**
     * Original stops must be distinguished from newly inserted stops,
     * even when the same floor appears more than once.
     */
    @Test
    void tracksOriginalStopsWhenFloorNumbersAreRepeated() {
        StopPlanner.PlanResult result = StopPlanner.planDetailed(
                5, List.of(7, 5), 5, 6);

        assertEquals(List.of(5, 6, 7, 5), result.stops());
        assertEquals(0, result.pickupIndex());
        assertEquals(1, result.destinationIndex());
        assertEquals(List.of(2, 3), result.originalStopIndices());
    }

    /**
     * Reusing an existing stop must preserve its original identity
     * and its position in the original-stop mapping.
     */
    @Test
    void tracksOriginalStopsWhenAnExistingStopIsReused() {
        StopPlanner.PlanResult result = StopPlanner.planDetailed(
                2, List.of(5, 7, 9), 7, 8);

        assertEquals(List.of(0, 1, 3), result.originalStopIndices());
    }
}
