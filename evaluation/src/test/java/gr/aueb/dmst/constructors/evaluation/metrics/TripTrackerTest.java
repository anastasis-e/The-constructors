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
 * Unit tests for {@link TripTracker}.
 */
class TripTrackerTest {

    // Base UTC timestamp used across test scenarios.
    private static final Instant BASE_TIME =
            Instant.parse("2026-11-25T10:00:00Z");

    /**
     * Verifies a completed trip after ENTERED followed by EXITED.
     */
    @Test
    void enteredThenExitedProducesCompletedTripWithDuration() {
        TripTracker tracker = new TripTracker();
        Instant exitTime = BASE_TIME.plusSeconds(30);

        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.PASSENGER_ENTERED, 1, "req-1",
                BASE_TIME
        ));
        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.PASSENGER_EXITED, 2, "req-1",
                exitTime
        ));

        List<TripTracker.Trip> trips = tracker.completedTrips();
        assertEquals(1, trips.size());
        assertEquals(0, tracker.activeTrips());
        assertEquals(Duration.ofSeconds(30), trips.get(0).travelTime());
    }

    /**
     * Verifies only ENTERED leaves zero completed trips and one active trip.
     */
    @Test
    void onlyEnteredLeavesZeroCompletedAndOneActiveTrip() {
        TripTracker tracker = new TripTracker();

        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.PASSENGER_ENTERED, 1, "req-1",
                BASE_TIME
        ));

        assertEquals(0, tracker.completedTrips().size());
        assertEquals(1, tracker.activeTrips());
    }

    /**
     * Verifies ARRIVED and DOORS_OPENED events are ignored.
     */
    @Test
    void arrivedAndDoorsOpenedAreIgnored() {
        TripTracker tracker = new TripTracker();

        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.ARRIVED, 2, "req-1", BASE_TIME
        ));
        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.DOORS_OPENED, 2, "req-1",
                BASE_TIME.plusSeconds(5)
        ));

        assertEquals(0, tracker.completedTrips().size());
        assertEquals(0, tracker.activeTrips());
    }

    /**
     * Verifies EXITED without prior ENTERED is ignored.
     */
    @Test
    void exitedWithoutEnteredIsIgnored() {
        TripTracker tracker = new TripTracker();

        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.PASSENGER_EXITED, 2, "req-1",
                BASE_TIME
        ));

        assertEquals(0, tracker.completedTrips().size());
        assertEquals(0, tracker.activeTrips());
    }

    /**
     * Verifies duplicate ENTERED for the same requestId keeps first time.
     */
    @Test
    void duplicateEnteredForSameRequestKeepsFirstTimestamp() {
        TripTracker tracker = new TripTracker();
        Instant secondEnter = BASE_TIME.plusSeconds(10);
        Instant exitTime = BASE_TIME.plusSeconds(40);

        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.PASSENGER_ENTERED, 1, "req-1",
                BASE_TIME
        ));
        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.PASSENGER_ENTERED, 1, "req-1",
                secondEnter
        ));
        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.PASSENGER_EXITED, 3, "req-1",
                exitTime
        ));

        List<TripTracker.Trip> trips = tracker.completedTrips();
        assertEquals(1, trips.size());
        assertEquals(BASE_TIME, trips.get(0).entered());
        assertEquals(Duration.ofSeconds(40), trips.get(0).travelTime());
    }

    /**
     * Verifies two passengers with different requestIds create two trips.
     */
    @Test
    void twoPassengersWithDifferentRequestIdsCreateTwoTrips() {
        TripTracker tracker = new TripTracker();

        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.PASSENGER_ENTERED, 1, "req-1",
                BASE_TIME
        ));
        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.PASSENGER_ENTERED, 1, "req-2",
                BASE_TIME.plusSeconds(5)
        ));
        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.PASSENGER_EXITED, 2, "req-1",
                BASE_TIME.plusSeconds(20)
        ));
        tracker.record(new ElevatorEvent(
                "elev-1", ElevatorEventType.PASSENGER_EXITED, 3, "req-2",
                BASE_TIME.plusSeconds(35)
        ));

        assertEquals(2, tracker.completedTrips().size());
        assertEquals(0, tracker.activeTrips());
    }

    /**
     * Verifies completedTrips() cannot be modified from outside.
     */
    @Test
    void completedTripsListIsUnmodifiable() {
        TripTracker tracker = new TripTracker();
        List<TripTracker.Trip> trips = tracker.completedTrips();

        assertThrows(UnsupportedOperationException.class, trips::clear);
    }
}