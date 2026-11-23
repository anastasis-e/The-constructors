package gr.aueb.dmst.constructors.evaluation.metrics;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Aggregated travel time statistics for completed elevator trips.
 *
 * @param trips total number of completed trips
 * @param averageTravelTime mean travel time across trips
 * @param minTravelTime shortest travel time among trips
 * @param maxTravelTime longest travel time among trips
 */
public record PerformanceMetrics(
        int trips,
        Duration averageTravelTime,
        Duration minTravelTime,
        Duration maxTravelTime) {

    /**
     * Computes travel time metrics from a list of completed trips.
     *
     * @param completedTrips list of completed trips
     * @return computed metrics, or zero durations if the list is empty
     */
    public static PerformanceMetrics of(
            List<TripTracker.Trip> completedTrips) {
        Objects.requireNonNull(
                completedTrips, "completedTrips must not be null");
        if (completedTrips.isEmpty()) {
            return new PerformanceMetrics(
                    0, Duration.ZERO, Duration.ZERO, Duration.ZERO);
        }

        Duration sum = Duration.ZERO;
        Duration min = null;
        Duration max = null;

        for (TripTracker.Trip trip : completedTrips) {
            Duration duration = trip.travelTime();
            sum = sum.plus(duration);
            if (min == null || duration.compareTo(min) < 0) {
                min = duration;
            }
            if (max == null || duration.compareTo(max) > 0) {
                max = duration;
            }
        }

        int count = completedTrips.size();
        Duration average = sum.dividedBy(count);
        return new PerformanceMetrics(count, average, min, max);
    }
}