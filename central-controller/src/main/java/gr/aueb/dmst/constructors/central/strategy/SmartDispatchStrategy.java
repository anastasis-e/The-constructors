
package gr.aueb.dmst.constructors.central.strategy;

import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.common.ElevatorRequest;
import gr.aueb.dmst.constructors.common.StopPlanner;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Chooses the elevator that serves a new passenger best, by simulating
 * the route of every candidate.
 *
 * <p>For each elevator, the strategy simulates the route after inserting
 * the new passenger's pickup and destination. It then calculates the
 * time needed to reach each stop.
 *
 * <p>The cost is:
 * {@code J = T_dest + W * delay_others}
 *
 * <p>Here, T_dest is the time until the new passenger reaches the
 * destination, while delay_others is the total extra time imposed
 * on passengers who already had scheduled stops.
 *
 * <p>The elevator with the lowest cost is selected. If two elevators
 * have the same cost, the one with the smaller ID wins.
 *
 * <p>This strategy only selects an elevator. It does not modify
 * the elevator's actual route.
 *
 * <p>The time constants are team assumptions, not requirements
 * defined in docs/interfaces.md.
 */
public class SmartDispatchStrategy implements DispatchStrategy {

    /** Default seconds needed to travel one floor. */
    public static final int DEFAULT_SECONDS_PER_FLOOR = 2;

    /** Default seconds spent at each stop. */
    public static final int DEFAULT_SECONDS_PER_STOP = 5;

    /** Default weight of the delay caused to other passengers. */
    public static final double DEFAULT_OTHERS_DELAY_WEIGHT = 0.5;

    private final int secondsPerFloor;
    private final int secondsPerStop;
    private final double othersDelayWeight;

    /** Stores an elevator and the result of its route simulation. */
    private record Candidate(
            ElevatorRegistration elevator,
            double cost,
            int pickupSeconds) {
    }

    /** Creates the strategy using the default time constants. */
    public SmartDispatchStrategy() {
        this(DEFAULT_SECONDS_PER_FLOOR, DEFAULT_SECONDS_PER_STOP,
                DEFAULT_OTHERS_DELAY_WEIGHT);
    }

    /**
     * Creates the strategy using custom time constants.
     *
     * @param secondsPerFloor seconds needed to travel one floor
     * @param secondsPerStop seconds spent at each stop
     * @param othersDelayWeight weight of delays to existing passengers
     */
    public SmartDispatchStrategy(
            int secondsPerFloor,
            int secondsPerStop,
            double othersDelayWeight) {

        if (secondsPerFloor < 0 || secondsPerStop < 0
                || !Double.isFinite(othersDelayWeight)
                || othersDelayWeight < 0) {
            throw new IllegalArgumentException(
                    "Time constants and weight must be valid and non-negative");
        }

        this.secondsPerFloor = secondsPerFloor;
        this.secondsPerStop = secondsPerStop;
        this.othersDelayWeight = othersDelayWeight;
    }

    /**
     * Simulates every available candidate and selects the one
     * with the lowest cost.
     *
     * @param request the passenger's request
     * @param elevators the elevators to consider
     * @return the best decision, or empty if no elevators are provided
     */
    @Override
    public Optional<DispatchDecision> selectElevator(
            ElevatorRequest request,
            List<ElevatorRegistration> elevators) {

        Objects.requireNonNull(request, "request cannot be null");
        Objects.requireNonNull(elevators, "elevators cannot be null");

        return elevators.stream()
                .map(elevator -> evaluate(request, elevator))
                .min(Comparator.comparingDouble(Candidate::cost)
                        .thenComparing(
                                candidate -> candidate.elevator().elevatorId()))
                .map(candidate -> new DispatchDecision(
                        candidate.elevator(),
                        candidate.pickupSeconds()));
    }

    /**
     * Simulates one elevator and calculates its cost for the request.
     */
    private Candidate evaluate(
            ElevatorRequest request,
            ElevatorRegistration elevator) {

        ElevatorInfo status = elevator.status();

        List<Integer> oldStops = status.nextStops();

        // Get the planned route and the exact positions of all relevant stops.
        StopPlanner.PlanResult plan = StopPlanner.planDetailed(
                status.currentFloor(),
                oldStops,
                request.sourceFloor(),
                request.destinationFloor());

        List<Integer> newRoute = plan.stops();

        // Calculate arrival times for the old and the new route.
        long[] oldTimes = arrivalTimes(status, oldStops);
        long[] newTimes = arrivalTimes(status, newRoute);

        // Use the exact indexes returned by StopPlanner.
        // This avoids confusing two stops that have the same floor number.
        int pickupIndex = plan.pickupIndex();
        int destinationIndex = plan.destinationIndex();

        // Calculate the extra delay imposed on existing passengers.
        double delay = othersDelay(
                plan.originalStopIndices(),
                oldTimes,
                newTimes);

        // Calculate the total cost of assigning this elevator.
        double cost = newTimes[destinationIndex]
                + othersDelayWeight * delay;

        // The API response expects the pickup estimate as an integer.
        int pickupSeconds = Math.toIntExact(newTimes[pickupIndex]);

        return new Candidate(elevator, cost, pickupSeconds);
    }

    /**
     * Calculates the arrival time at every stop, in seconds from now.
     *
     * <p>The time spent at a stop is added after reaching it, so it
     * affects only the arrival times of subsequent stops.
     *
     * <p>If the doors are already open at a different floor from the
     * first scheduled stop, one stop duration is added before travelling.
     */
    private long[] arrivalTimes(
            ElevatorInfo status,
            List<Integer> stops) {

        long[] arrival = new long[stops.size()];

        long time = 0;
        int position = status.currentFloor();

        boolean doorsBusy = status.doorState() == DoorStatus.OPEN
                && !stops.isEmpty()
                && stops.get(0) != position;

        if (doorsBusy) {
            time += secondsPerStop;
        }

        for (int i = 0; i < stops.size(); i++) {

            int stop = stops.get(i);

            // Calculate the travel time to the next stop.
            long floorDistance = Math.abs((long) stop - position);

            time += floorDistance * secondsPerFloor;

            // Store the arrival time before spending time at the stop.
            arrival[i] = time;

            // Account for the time spent serving passengers at this stop.
            time += secondsPerStop;

            position = stop;
        }

        return arrival;
    }

    /**
     * Calculates the total extra delay imposed on the original stops.
     *
     * <p>The originalStopIndices list tells us exactly where each old
     * stop appears in the new route. We do not compare floor numbers,
     * because the same floor can appear multiple times.
     *
     * @param originalStopIndices positions of the original stops
     *        in the new route
     * @param oldTimes arrival times in the original route
     * @param newTimes arrival times in the new route
     * @return the total additional delay in seconds
     */
    private double othersDelay(
            List<Integer> originalStopIndices,
            long[] oldTimes,
            long[] newTimes) {

        double delay = 0;

        for (int i = 0; i < originalStopIndices.size(); i++) {

            // Find the exact position of this original stop in the new route.
            int newIndex = originalStopIndices.get(i);

            // Compare its new arrival time with its original arrival time.
            long extraTime = newTimes[newIndex] - oldTimes[i];

            // Only positive delays count towards the cost.
            delay += Math.max(0L, extraTime);
        }

        return delay;
    }
}
