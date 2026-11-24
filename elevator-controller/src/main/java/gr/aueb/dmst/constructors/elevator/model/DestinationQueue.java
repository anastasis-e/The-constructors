package gr.aueb.dmst.constructors.elevator.model;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DispatchRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * The stops an elevator still has to serve, ordered with the LOOK algorithm:
 * the elevator keeps its direction while there are stops ahead, then reverses.
 *
 * <p>Each request has two stops. Its destination becomes a stop only after
 * the passenger has entered at the pickup floor, so a passenger is never
 * "dropped off" before being picked up.
 *
 * <p>The queue is thread-safe: the REST server adds requests while the
 * controller's thread serves them.
 */
public final class DestinationQueue {

    private final Map<Integer, List<String>> pickups = new HashMap<>();
    private final Map<Integer, List<String>> dropoffs = new HashMap<>();
    private final Map<String, Integer> destinations = new HashMap<>();
    private final Set<String> activeRequests = new HashSet<>();

    /** Creates an empty queue. */
    public DestinationQueue() {
        // Starts with no stops
    }

    /**
     * The result of serving a floor.
     *
     * @param floor the floor that was served
     * @param exited the requests whose passengers left the elevator here
     * @param entered the requests whose passengers entered the elevator here
     */
    public record ServedStop(int floor, List<String> exited, List<String> entered) {

        /** Makes the lists unmodifiable. */
        public ServedStop {
            exited = List.copyOf(exited);
            entered = List.copyOf(entered);
        }
    }

    /**
     * Adds a request: its pickup floor becomes a stop.
     *
     * @param request the command from the central controller
     * @throws IllegalArgumentException if a request with the same identifier is still active
     */
    public synchronized void add(DispatchRequest request) {
        Objects.requireNonNull(request, "request");
        if (!activeRequests.add(request.requestId())) {
            throw new IllegalArgumentException("Request already in progress: " + request.requestId());
        }
        pickups.computeIfAbsent(request.pickupFloor(), floor -> new ArrayList<>())
                .add(request.requestId());
        destinations.put(request.requestId(), request.destinationFloor());
        notifyAll();
    }

    /**
     * Checks whether there is nothing left to do.
     *
     * @return {@code true} if there are no stops
     */
    public synchronized boolean isEmpty() {
        return pickups.isEmpty() && dropoffs.isEmpty();
    }

    /**
     * Checks whether the elevator must stop at a floor.
     *
     * @param floor the floor to check
     * @return {@code true} if a passenger waits there or must leave there
     */
    public synchronized boolean hasStopAt(int floor) {
        return pickups.containsKey(floor) || dropoffs.containsKey(floor);
    }

    /**
     * Decides the direction to travel next (LOOK algorithm).
     *
     * <p>The elevator keeps its direction while there are stops ahead; otherwise it
     * reverses. An elevator without a direction heads for the nearest stop, preferring
     * up on a tie.
     *
     * @param floor the current floor
     * @param current the current direction
     * @return the direction to travel, or {@link Direction#NONE} if there is no stop
     *         away from the current floor
     */
    public synchronized Direction nextDirection(int floor, Direction current) {
        NavigableSet<Integer> stops = stops();
        Integer above = stops.higher(floor);
        Integer below = stops.lower(floor);
        if (above == null && below == null) {
            return Direction.NONE;
        }
        if (current == Direction.UP) {
            return above != null ? Direction.UP : Direction.DOWN;
        }
        if (current == Direction.DOWN) {
            return below != null ? Direction.DOWN : Direction.UP;
        }
        if (below == null) {
            return Direction.UP;
        }
        if (above == null) {
            return Direction.DOWN;
        }
        return above - floor <= floor - below ? Direction.UP : Direction.DOWN;
    }

    /**
     * Lists the stops in the order they will be served.
     *
     * <p>Destinations of passengers who have not entered yet are not included,
     * since they become stops only after boarding.
     *
     * @param floor the current floor
     * @param current the current direction
     * @return the floors to stop at, in service order
     */
    public synchronized List<Integer> stopsInServiceOrder(int floor, Direction current) {
        NavigableSet<Integer> stops = stops();
        List<Integer> order = new ArrayList<>();
        if (stops.contains(floor)) {
            order.add(floor);
        }
        NavigableSet<Integer> above = stops.tailSet(floor, false);
        NavigableSet<Integer> below = stops.headSet(floor, false).descendingSet();
        if (nextDirection(floor, current) == Direction.DOWN) {
            order.addAll(below);
            order.addAll(above);
        } else {
            order.addAll(above);
            order.addAll(below);
        }
        return order;
    }

    /**
     * Serves a floor: passengers for this floor leave and waiting passengers board,
     * after which their destinations become stops.
     *
     * @param floor the floor where the elevator stopped with open doors
     * @return who left and who entered
     */
    public synchronized ServedStop serve(int floor) {
        List<String> exited = removeAt(dropoffs, floor);
        List<String> entered = removeAt(pickups, floor);
        exited.forEach(activeRequests::remove);
        for (String requestId : entered) {
            int destination = destinations.remove(requestId);
            dropoffs.computeIfAbsent(destination, f -> new ArrayList<>()).add(requestId);
        }
        return new ServedStop(floor, exited, entered);
    }

    /**
     * Waits until there is at least one stop.
     *
     * @throws InterruptedException if the waiting thread is interrupted
     */
    public synchronized void awaitWork() throws InterruptedException {
        while (isEmpty()) {
            wait();
        }
    }

    private NavigableSet<Integer> stops() {
        NavigableSet<Integer> stops = new TreeSet<>(pickups.keySet());
        stops.addAll(dropoffs.keySet());
        return stops;
    }

    private static List<String> removeAt(Map<Integer, List<String>> stops, int floor) {
        List<String> requests = stops.remove(floor);
        return requests == null ? List.of() : requests;
    }
}