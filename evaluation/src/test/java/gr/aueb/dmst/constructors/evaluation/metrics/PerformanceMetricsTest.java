package gr.aueb.dmst.constructors.evaluation.metrics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import gr.aueb.dmst.constructors.common.ElevatorEvent;
import gr.aueb.dmst.constructors.common.ElevatorEventType;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link PerformanceMetrics}.
 */
class PerformanceMetricsTest {

    // Base UTC timestamp used across test scenarios.
    private static final Instant BASE_TIME =
            Instant.parse("2026-11-25T10:00:00Z");

    private static TripTracker.Trip tripWithDuration(
            String requestId, long seconds) {
        Instant exit = BASE_TIME.plusSeconds(seconds);
        return new TripTracker.Trip(requestId, "A", BASE_TIME, exit);
    }

    /**
     * Verifies empty list produces zero trips and zero durations.
     */
    @Test
    void emptyListReturnsZeroTripsAndZeroDurations() {
        PerformanceMetrics metrics = PerformanceMetrics.of(List.of());

        assertEquals(0, metrics.trips());
        assertEquals(Duration.ZERO, metrics.averageTravelTime());
        assertEquals(Duration.ZERO, metrics.minTravelTime());
        assertEquals(Duration.ZERO, metrics.maxTravelTime());
    }

    /**
     * Verifies single 30-second trip sets average, min, and max to 30s.
     */
    @Test
    void singleTripSetsAverageMinAndMaxEqual() {
        List<TripTracker.Trip> trips = List.of(tripWithDuration("req-1", 30));

        PerformanceMetrics metrics = PerformanceMetrics.of(trips);
        Duration expected = Duration.ofSeconds(30);

        assertEquals(1, metrics.trips());
        assertEquals(expected, metrics.averageTravelTime());
        assertEquals(expected, metrics.minTravelTime());
        assertEquals(expected, metrics.maxTravelTime());
    }

    /**
     * Verifies three trips of 10s, 20s, and 60s produce expected stats.
     */
    @Test
    void threeTripsComputeExpectedAverageMinAndMax() {
        List<TripTracker.Trip> trips = List.of(
                tripWithDuration("req-1", 10),
                tripWithDuration("req-2", 20),
                tripWithDuration("req-3", 60)
        );

        PerformanceMetrics metrics = PerformanceMetrics.of(trips);

        assertEquals(3, metrics.trips());
        assertEquals(Duration.ofSeconds(30), metrics.averageTravelTime());
        assertEquals(Duration.ofSeconds(10), metrics.minTravelTime());
        assertEquals(Duration.ofSeconds(60), metrics.maxTravelTime());
    }

    /**
     * Verifies two trips of 10s and 15s produce 12.5s average duration.
     */
    @Test
    void twoTripsComputeFractionalAverageDuration() {
        List<TripTracker.Trip> trips = List.of(
                tripWithDuration("req-1", 10),
                tripWithDuration("req-2", 15)
        );

        PerformanceMetrics metrics = PerformanceMetrics.of(trips);

        assertEquals(2, metrics.trips());
        assertEquals(Duration.ofMillis(12500), metrics.averageTravelTime());
    }

    /**
     * Verifies null list throws NullPointerException.
     */
    @Test
    void nullListThrowsNullPointerException() {
        assertThrows(
                NullPointerException.class,
                () -> PerformanceMetrics.of(null));
    }

    /**
     * Verifies integration with TripTracker for two completed passenger trips.
     */
    @Test
    void integrationWithTripTrackerComputesTripsAndAverage() {
        TripTracker tracker = new TripTracker();

        tracker.record(new ElevatorEvent(
                "A", ElevatorEventType.PASSENGER_ENTERED, 1, "req-1",
                BASE_TIME
        ));
        tracker.record(new ElevatorEvent(
                "A", ElevatorEventType.PASSENGER_EXITED, 2, "req-1",
                BASE_TIME.plusSeconds(10)
        ));
        tracker.record(new ElevatorEvent(
                "B", ElevatorEventType.PASSENGER_ENTERED, 1, "req-2",
                BASE_TIME
        ));
        tracker.record(new ElevatorEvent(
                "B", ElevatorEventType.PASSENGER_EXITED, 3, "req-2",
                BASE_TIME.plusSeconds(20)
        ));

        PerformanceMetrics metrics =
                PerformanceMetrics.of(tracker.completedTrips());

        assertEquals(2, metrics.trips());
        assertEquals(Duration.ofSeconds(15), metrics.averageTravelTime());
    }
}