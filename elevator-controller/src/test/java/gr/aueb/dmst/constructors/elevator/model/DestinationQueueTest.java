package gr.aueb.dmst.constructors.elevator.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DispatchRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

class DestinationQueueTest {

    private static DestinationQueue queueWithPickups(int... floors) {
        DestinationQueue queue = new DestinationQueue();
        for (int floor : floors) {
            queue.add(new DispatchRequest("r-" + floor, floor, floor == 0 ? 1 : 0));
        }
        return queue;
    }

    @Test
    void startsEmpty() {
        DestinationQueue queue = new DestinationQueue();

        assertTrue(queue.isEmpty());
        assertEquals(Direction.NONE, queue.nextDirection(5, Direction.UP));
        assertEquals(List.of(), queue.stopsInServiceOrder(5, Direction.NONE));
    }

    @Test
    void destinationBecomesAStopOnlyAfterBoarding() {
        DestinationQueue queue = new DestinationQueue();
        queue.add(new DispatchRequest("r-1", 3, 8));

        assertTrue(queue.hasStopAt(3));
        assertFalse(queue.hasStopAt(8));

        DestinationQueue.ServedStop pickup = queue.serve(3);
        assertEquals(List.of("r-1"), pickup.entered());
        assertEquals(List.of(), pickup.exited());
        assertTrue(queue.hasStopAt(8));

        DestinationQueue.ServedStop dropoff = queue.serve(8);
        assertEquals(List.of("r-1"), dropoff.exited());
        assertTrue(queue.isEmpty());
    }

    @Test
    void servesSeveralPassengersAtOneFloor() {
        DestinationQueue queue = new DestinationQueue();
        queue.add(new DispatchRequest("r-1", 2, 6));
        queue.add(new DispatchRequest("r-2", 4, 2));
        queue.serve(4);

        DestinationQueue.ServedStop served = queue.serve(2);

        assertEquals(List.of("r-2"), served.exited());
        assertEquals(List.of("r-1"), served.entered());
    }

    @Test
    void servingAFloorWithoutStopsChangesNothing() {
        DestinationQueue queue = queueWithPickups(7);

        DestinationQueue.ServedStop served = queue.serve(2);

        assertEquals(List.of(), served.entered());
        assertEquals(List.of(), served.exited());
        assertTrue(queue.hasStopAt(7));
    }

    @Test
    void keepsDirectionWhileStopsRemainAhead() {
        DestinationQueue queue = queueWithPickups(2, 7);

        assertEquals(Direction.UP, queue.nextDirection(5, Direction.UP));
        assertEquals(Direction.DOWN, queue.nextDirection(5, Direction.DOWN));
    }

    @Test
    void reversesWhenNoStopsRemainAhead() {
        assertEquals(Direction.DOWN, queueWithPickups(2).nextDirection(5, Direction.UP));
        assertEquals(Direction.UP, queueWithPickups(7).nextDirection(5, Direction.DOWN));
    }

    @Test
    void withoutDirectionHeadsForTheNearestStop() {
        assertEquals(Direction.UP, queueWithPickups(2, 7).nextDirection(5, Direction.NONE));
        assertEquals(Direction.DOWN, queueWithPickups(4, 9).nextDirection(5, Direction.NONE));
        assertEquals(Direction.UP, queueWithPickups(4, 6).nextDirection(5, Direction.NONE));
    }

    @Test
    void noDirectionNeededWhenTheOnlyStopIsHere() {
        assertEquals(Direction.NONE, queueWithPickups(5).nextDirection(5, Direction.NONE));
    }

    @Test
    void listsStopsInLookOrder() {
        DestinationQueue queue = queueWithPickups(2, 4, 7, 9);

        assertEquals(List.of(7, 9, 4, 2), queue.stopsInServiceOrder(5, Direction.UP));
        assertEquals(List.of(4, 2, 7, 9), queue.stopsInServiceOrder(5, Direction.DOWN));
    }

    @Test
    void listsTheCurrentFloorFirst() {
        DestinationQueue queue = queueWithPickups(5, 7, 2);

        assertEquals(List.of(5, 7, 2), queue.stopsInServiceOrder(5, Direction.UP));
    }

    @Test
    void rejectsARequestAlreadyInProgress() {
        DestinationQueue queue = new DestinationQueue();
        queue.add(new DispatchRequest("r-1", 3, 8));
        queue.serve(3);

        assertThrows(IllegalArgumentException.class,
                () -> queue.add(new DispatchRequest("r-1", 1, 2)));
    }

    @Test
    void acceptsAFinishedRequestIdAgain() {
        DestinationQueue queue = new DestinationQueue();
        queue.add(new DispatchRequest("r-1", 3, 8));
        queue.serve(3);
        queue.serve(8);

        queue.add(new DispatchRequest("r-1", 1, 2));

        assertTrue(queue.hasStopAt(1));
    }

    @Test
    void awaitWorkWakesUpWhenARequestArrives() throws InterruptedException {
        DestinationQueue queue = new DestinationQueue();
        Thread waiter = new Thread(() -> {
            try {
                queue.awaitWork();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        waiter.start();

        queue.add(new DispatchRequest("r-1", 3, 8));
        waiter.join(2000);

        assertFalse(waiter.isAlive());
    }
}