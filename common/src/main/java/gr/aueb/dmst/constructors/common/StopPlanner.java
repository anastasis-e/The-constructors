package gr.aueb.dmst.constructors.common;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Decides where a new passenger's pickup and destination floors are
 * inserted into an elevator's ordered list of stops.
 *
 * <p>The rule is a simple version of "collective control" (LOOK):
 * a stop is inserted where the elevator already travels in the same
 * direction as the passenger. If there is no such place, the stop is
 * appended at the end of the route.
 *
 * <p>The same class is meant to be used by the central controller
 * (to simulate the route) and by the elevator controller (to apply it),
 * so that the estimate and the real behaviour always agree.
 *
 * <p>This class has no state and does not modify its inputs.
 */
public final class StopPlanner {

    private StopPlanner() {
        // Only static methods, so no objects of this class.
    }

    /**
     * Returns the new list of stops after adding a passenger.
     *
     * @param currentFloor the elevator's current floor
     * @param stops the current stops, in the order they will be served
     * @param pickup the floor where the passenger waits
     * @param destination the floor where the passenger wants to go
     * @return a new, unmodifiable list with the pickup and the destination
     *         added; the destination always comes after the pickup
     * @throws IllegalArgumentException if a floor is negative or if
     *         pickup and destination are the same
     */
    public static List<Integer> plan(int currentFloor, List<Integer> stops,
            int pickup, int destination) {

        Objects.requireNonNull(stops, "stops cannot be null");
        if (currentFloor < 0 || pickup < 0 || destination < 0) {
            throw new IllegalArgumentException("Floors cannot be negative");
        }
        if (pickup == destination) {
            throw new IllegalArgumentException(
                    "Destination is the same as the pickup floor: " + pickup);
        }

        // The passenger's direction decides which segments are suitable.
        boolean goingUp = destination > pickup;

        // Work on a copy, so the caller's list never changes.
        List<Integer> route = new ArrayList<>(stops);

        int pickupIndex = place(route, currentFloor, pickup, goingUp, 0);

        // The destination is searched only after the pickup.
        place(route, currentFloor, destination, goingUp, pickupIndex + 1);

        return List.copyOf(route);
    }

    /**
     * Puts one floor into the route and returns its index.
     * Segment k is the part of the route that ends at stop k.
     * It starts at the current floor (k = 0) or at stop k - 1.
     */
    private static int place(List<Integer> route, int currentFloor,
            int floor, boolean goingUp, int firstSegment) {

        for (int k = firstSegment; k < route.size(); k++) {
            int from = (k == 0) ? currentFloor : route.get(k - 1);
            int to = route.get(k);

            if (!sameDirection(from, to, goingUp)) {
                continue;
            }
            if (floor == to) {
                // The stop already exists on a suitable segment: reuse it.
                return k;
            }
            if (isBetween(floor, from, to)
                    || (k == 0 && floor == from)) {
                route.add(k, floor);
                return k;
            }
        }

        // No suitable segment. Reuse the last stop if it is the same floor,
        // otherwise append the floor at the end.
        int last = route.size() - 1;
        if (last >= firstSegment && route.get(last) == floor) {
            return last;
        }
        route.add(floor);
        return route.size() - 1;
    }

    /** A segment suits the passenger if it goes the same way (or is flat). */
    private static boolean sameDirection(int from, int to, boolean goingUp) {
        return from == to || (goingUp ? from < to : from > to);
    }

    /** True if the floor is strictly between the two ends of a segment. */
    private static boolean isBetween(int floor, int from, int to) {
        return floor > Math.min(from, to) && floor < Math.max(from, to);
    }
}
