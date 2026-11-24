package gr.aueb.dmst.constructors.elevator.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DispatchRequest;
import gr.aueb.dmst.constructors.common.DoorStatus;
import gr.aueb.dmst.constructors.common.ElevatorEvent;
import gr.aueb.dmst.constructors.common.ElevatorEventType;
import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.common.ElevatorStatus;
import gr.aueb.dmst.constructors.elevator.hardware.Display;
import gr.aueb.dmst.constructors.elevator.hardware.Door;
import gr.aueb.dmst.constructors.elevator.hardware.Motor;
import gr.aueb.dmst.constructors.elevator.model.DestinationQueue;
import gr.aueb.dmst.constructors.elevator.model.Elevator;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class ElevatorControllerTest {

    private static final Instant NOW = Instant.parse("2026-11-25T10:00:00Z");

    /** Motor that moves instantly and remembers each move. */
    private static final class RecordingMotor implements Motor {
        final List<Direction> moves = Collections.synchronizedList(new ArrayList<>());

        @Override
        public void moveOneFloor(Direction direction) {
            moves.add(direction);
        }
    }

    /** Doors that open and close instantly. */
    private static final class InstantDoor implements Door {
        @Override
        public void open() {
            // Instant
        }

        @Override
        public void close() {
            // Instant
        }
    }

    /** Display that remembers what it showed. */
    private static final class RecordingDisplay implements Display {
        final List<ElevatorInfo> shown = Collections.synchronizedList(new ArrayList<>());

        @Override
        public void show(ElevatorInfo info) {
            shown.add(info);
        }
    }

    /** Observer that remembers every notification. */
    private static final class RecordingObserver implements ElevatorObserver {
        final List<ElevatorInfo> statuses = Collections.synchronizedList(new ArrayList<>());
        final List<ElevatorEvent> events = Collections.synchronizedList(new ArrayList<>());

        @Override
        public void statusChanged(ElevatorInfo info) {
            statuses.add(info);
        }

        @Override
        public void eventOccurred(ElevatorEvent event) {
            events.add(event);
        }

        List<ElevatorEventType> eventTypes() {
            return events.stream().map(ElevatorEvent::type).toList();
        }

        List<Integer> arrivals() {
            return events.stream()
                    .filter(e -> e.type() == ElevatorEventType.ARRIVED)
                    .map(ElevatorEvent::floor)
                    .toList();
        }
    }

    private final RecordingMotor motor = new RecordingMotor();
    private final RecordingDisplay display = new RecordingDisplay();
    private final RecordingObserver observer = new RecordingObserver();

    private ElevatorController controllerAt(int floor, ElevatorObserver... extraObservers) {
        List<ElevatorObserver> observers = new ArrayList<>(List.of(extraObservers));
        observers.add(observer);
        return new ElevatorController(new Elevator("A", floor, 0, 9), new DestinationQueue(),
                motor, new InstantDoor(), display, observers, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static void runUntilIdle(ElevatorController controller) throws InterruptedException {
        for (int i = 0; i < 1000; i++) {
            if (!controller.step()) {
                return;
            }
        }
        throw new AssertionError("The elevator never became idle");
    }

    @Test
    void picksUpAndDropsOffAPassenger() throws InterruptedException {
        ElevatorController controller = controllerAt(0);
        controller.accept(new DispatchRequest("r-1", 2, 4));

        runUntilIdle(controller);

        assertEquals(List.of(Direction.UP, Direction.UP, Direction.UP, Direction.UP), motor.moves);
        assertEquals(List.of(
                ElevatorEventType.ARRIVED, ElevatorEventType.DOORS_OPENED,
                ElevatorEventType.PASSENGER_ENTERED, ElevatorEventType.DOORS_CLOSED,
                ElevatorEventType.ARRIVED, ElevatorEventType.DOORS_OPENED,
                ElevatorEventType.PASSENGER_EXITED, ElevatorEventType.DOORS_CLOSED),
                observer.eventTypes());
        assertEquals(List.of(2, 4), observer.arrivals());
    }

    @Test
    void endsIdleWithClosedDoorsAndNoDirection() throws InterruptedException {
        ElevatorController controller = controllerAt(0);
        controller.accept(new DispatchRequest("r-1", 2, 4));

        runUntilIdle(controller);

        ElevatorInfo info = controller.snapshot();
        assertEquals(4, info.currentFloor());
        assertEquals(ElevatorStatus.IDLE, info.status());
        assertEquals(Direction.NONE, info.direction());
        assertEquals(DoorStatus.CLOSED, info.doorStatus());
        assertEquals(List.of(), info.nextStops());
    }

    @Test
    void servesAPassengerAtTheCurrentFloorWithoutMoving() throws InterruptedException {
        ElevatorController controller = controllerAt(3);
        controller.accept(new DispatchRequest("r-1", 3, 1));

        controller.step();

        assertEquals(List.of(), motor.moves);
        assertEquals(List.of(3), observer.arrivals());
    }

    @Test
    void servesStopsInLookOrder() throws InterruptedException {
        ElevatorController controller = controllerAt(5);
        controller.accept(new DispatchRequest("r-up", 7, 9));
        controller.accept(new DispatchRequest("r-down", 3, 1));

        runUntilIdle(controller);

        assertEquals(List.of(7, 9, 3, 1), observer.arrivals());
    }

    @Test
    void picksUpPassengersOnTheWay() throws InterruptedException {
        ElevatorController controller = controllerAt(0);
        controller.accept(new DispatchRequest("r-1", 1, 8));
        controller.step();
        controller.step();
        controller.accept(new DispatchRequest("r-2", 4, 6));

        runUntilIdle(controller);

        assertEquals(List.of(1, 4, 6, 8), observer.arrivals());
    }

    @Test
    void rejectsFloorsOutsideTheBuilding() {
        ElevatorController controller = controllerAt(0);

        assertThrows(IllegalArgumentException.class,
                () -> controller.accept(new DispatchRequest("r-1", 2, 12)));
        assertThrows(IllegalArgumentException.class,
                () -> controller.accept(new DispatchRequest("r-2", -1, 3)));
        assertEquals(List.of(), controller.snapshot().nextStops());
    }

    @Test
    void reportsTheNewStopWhenARequestArrives() {
        ElevatorController controller = controllerAt(0);

        controller.accept(new DispatchRequest("r-1", 2, 4));

        assertEquals(List.of(2), controller.snapshot().nextStops());
        assertEquals(List.of(2), observer.statuses.get(0).nextStops());
        assertEquals(List.of(2), display.shown.get(0).nextStops());
    }

    @Test
    void reportsEveryFloorItReaches() throws InterruptedException {
        ElevatorController controller = controllerAt(0);
        controller.accept(new DispatchRequest("r-1", 3, 0));

        controller.step();
        controller.step();
        controller.step();

        List<Integer> floors = observer.statuses.stream().map(ElevatorInfo::currentFloor).toList();
        assertTrue(floors.containsAll(List.of(1, 2, 3)), floors.toString());
    }

    @Test
    void stampsEventsWithTheClock() throws InterruptedException {
        ElevatorController controller = controllerAt(3);
        controller.accept(new DispatchRequest("r-1", 3, 1));

        controller.step();

        assertTrue(observer.events.stream().allMatch(e -> e.timestamp().equals(NOW)));
        assertTrue(observer.events.stream().allMatch(e -> e.elevatorId().equals("A")));
    }

    @Test
    void aFailingObserverDoesNotStopTheElevator() throws InterruptedException {
        ElevatorObserver broken = new ElevatorObserver() {
            @Override
            public void statusChanged(ElevatorInfo info) {
                throw new IllegalStateException("server down");
            }

            @Override
            public void eventOccurred(ElevatorEvent event) {
                throw new IllegalStateException("server down");
            }
        };
        ElevatorController controller = controllerAt(0, broken);
        controller.accept(new DispatchRequest("r-1", 1, 2));

        runUntilIdle(controller);

        assertEquals(2, controller.snapshot().currentFloor());
    }

    @Test
    void doesNothingWithoutRequests() throws InterruptedException {
        ElevatorController controller = controllerAt(4);

        assertFalse(controller.step());
        assertEquals(List.of(), observer.statuses);
    }

    @Test
    void runServesRequestsOnItsOwnThreadUntilInterrupted() throws InterruptedException {
        ElevatorController controller = controllerAt(0);
        Thread worker = new Thread(controller);
        worker.start();

        controller.accept(new DispatchRequest("r-1", 1, 3));
        long deadline = System.currentTimeMillis() + 2000;
        while (!observer.eventTypes().contains(ElevatorEventType.PASSENGER_EXITED)
                && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        worker.interrupt();
        worker.join(2000);

        assertTrue(observer.eventTypes().contains(ElevatorEventType.PASSENGER_EXITED));
        assertFalse(worker.isAlive());
    }
}