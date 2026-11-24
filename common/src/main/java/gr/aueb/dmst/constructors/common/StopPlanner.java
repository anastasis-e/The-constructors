
package gr.aueb.dmst.constructors.common;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Decides where a new passenger's pickup and destination floors are
 * inserted into an elevator's ordered list of stops.
 *
 * <p>The rule is a simple version of collective control (LOOK):
 * a stop is inserted where the elevator already travels in the same
 * direction as the passenger. If there is no such place, the stop
 * is appended at the end of the route.
 *
 * <p>The same class is used by the central controller to simulate
 * a route and by the elevator controller to apply it.
 *
 * <p>This class has no state and does not modify its inputs.
 */
public final class StopPlanner {

    private StopPlanner() {
        // Only static methods are used, so objects are not needed.
    }

    /**
     * Stores the planned route and the exact positions of the
     * passenger's pickup, destination and original stops.
     *
     * @param stops the complete planned route
     * @param pickupIndex the position of the passenger's pickup
     * @param destinationIndex the position of the passenger's destination
     * @param originalStopIndices positions of the original stops in the
     *        new route, in their original order
     */
    public record PlanResult(
            List<Integer> stops,
            int pickupIndex,
            int destinationIndex,
            List<Integer> originalStopIndices) {

        public PlanResult {
            Objects.requireNonNull(stops, "stops cannot be null");
            Objects.requireNonNull(originalStopIndices,
                    "originalStopIndices cannot be null");

            stops = List.copyOf(stops);
            originalStopIndices = List.copyOf(originalStopIndices);

            if (pickupIndex < 0 || pickupIndex >= stops.size()) {
                throw new IllegalArgumentException(
                        "Invalid pickup index: " + pickupIndex);
            }

            if (destinationIndex <= pickupIndex
                    || destinationIndex >= stops.size()) {
                throw new IllegalArgumentException(
                        "Invalid destination index: " + destinationIndex);
            }

            int previousIndex = -1;

            for (int index : originalStopIndices) {
                if (index < 0 || index >= stops.size()
                        || index <= previousIndex) {
                    throw new IllegalArgumentException(
                            "Invalid original stop index: " + index);
                }

                previousIndex = index;
            }
        }
    }

    /**
     * Returns the new list of stops after adding a passenger.
     *
     * <p>This method is kept for compatibility with existing code.
     * Use {@link #planDetailed(int, List, int, int)} when the exact
     * positions of the new passenger's stops are also needed.
     *
     * @param currentFloor the elevator's current floor
     * @param stops the current stops, in the order they will be served
     * @param pickup the floor where the passenger waits
     * @param destination the floor where the passenger wants to go
     * @return a new, unmodifiable list of stops
     */
    public static List<Integer> plan(int currentFloor, List<Integer> stops,
            int pickup, int destination) {

        return planDetailed(
                currentFloor, stops, pickup, destination).stops();
    }

    /**
     * Plans the new route and identifies the exact positions of
     * the passenger's pickup, destination and original stops.
     *
     * <p>Original stops are tracked by their original indices,
     * not by their floor numbers. This is important because the
     * same floor can appear more than once in the route.
     *
     * @param currentFloor the elevator's current floor
     * @param stops the current stops, in the order they will be served
     * @param pickup the floor where the passenger waits
     * @param destination the floor where the passenger wants to go
     * @return the planned route and the exact positions of its stops
     * @throws IllegalArgumentException if a floor is negative or if
     *         pickup and destination are the same
     * @throws NullPointerException if stops is null
     */
    public static PlanResult planDetailed(int currentFloor,
            List<Integer> stops, int pickup, int destination) {

        Objects.requireNonNull(stops, "stops cannot be null");

        if (currentFloor < 0 || pickup < 0 || destination < 0) {
            throw new IllegalArgumentException(
                    "Floors cannot be negative");
        }

        if (pickup == destination) {
            throw new IllegalArgumentException(
                    "Destination is the same as the pickup floor: "
                            + pickup);
        }

        // Work with a copy so the caller's original list is not modified.
        List<Integer> route = new ArrayList<>(List.copyOf(stops));

        // Each original stop keeps its original index.
        // Newly inserted stops will receive -1.
        List<Integer> originalIndices = new ArrayList<>();

        for (int i = 0; i < route.size(); i++) {
            originalIndices.add(i);
        }

        // The passenger's direction determines suitable route segments.
        boolean goingUp = destination > pickup;

        // Insert or reuse the pickup and remember its exact position.
        int pickupIndex = place(
                route, originalIndices, currentFloor,
                pickup, goingUp, 0);

        // Search for the destination only after the pickup position.
        int destinationIndex = place(
                route, originalIndices, currentFloor,
                destination, goingUp, pickupIndex + 1);

        // Translate the tracking list into the positions of all
        // original stops in their original order.
        List<Integer> originalStopIndices = new ArrayList<>(
                java.util.Collections.nCopies(stops.size(), -1));

        for (int routeIndex = 0;
                routeIndex < originalIndices.size(); routeIndex++) {

            int originalIndex = originalIndices.get(routeIndex);

            if (originalIndex >= 0) {
                originalStopIndices.set(originalIndex, routeIndex);
            }
        }

        return new PlanResult(
                route, pickupIndex, destinationIndex,
                originalStopIndices);
    }

    /**
     * Inserts one floor into the route and returns its exact index.
     *
     * <p>The parallel originalIndices list tracks which route entries
     * came from the original route. An inserted stop receives -1.
     *
     * <p>Segment k ends at stop k. It starts at the current floor
     * when k is zero, or at stop k - 1 otherwise.
     */
    private static int place(List<Integer> route,
            List<Integer> originalIndices, int currentFloor,
            int floor, boolean goingUp, int firstSegment) {

        for (int k = firstSegment; k < route.size(); k++) {
            int from = (k == 0) ? currentFloor : route.get(k - 1);
            int to = route.get(k);

            if (!sameDirection(from, to, goingUp)) {
                continue;
            }

            if (floor == to) {
                // Reuse an existing stop on a suitable segment.
                return k;
            }

            if (isBetween(floor, from, to)
                    || (k == 0 && floor == from)) {

                route.add(k, floor);
                originalIndices.add(k, -1);
                return k;
            }
        }

        // No suitable segment was found. Reuse the last stop if possible.
        int last = route.size() - 1;

        if (last >= firstSegment && route.get(last) == floor) {
            return last;
        }

        // Otherwise, append the new stop at the end.
        route.add(floor);
        originalIndices.add(-1);

        return route.size() - 1;
    }

    /** Checks whether a segment follows the passenger's direction. */
    private static boolean sameDirection(int from, int to,
            boolean goingUp) {

        return from == to || (goingUp ? from < to : from > to);
    }

    /** Checks whether a floor is strictly between two segment endpoints. */
    private static boolean isBetween(int floor, int from, int to) {
        return floor > Math.min(from, to)
                && floor < Math.max(from, to);
    }
}
