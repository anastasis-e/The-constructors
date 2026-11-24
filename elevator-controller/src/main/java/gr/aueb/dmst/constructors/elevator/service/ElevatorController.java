package gr.aueb.dmst.constructors.elevator.service;

import gr.aueb.dmst.constructors.common.Direction;
import gr.aueb.dmst.constructors.common.DispatchRequest;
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
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The control logic of one elevator: it accepts commands from the central
 * controller and drives the motor and doors to serve them.
 *
 * <p>The work is done one {@link #step()} at a time, which makes the logic
 * easy to test without threads or real time. {@link #run()} repeats the steps
 * on the controller's own thread.
 */
public final class ElevatorController implements Runnable {

    private static final Logger LOG = Logger.getLogger(ElevatorController.class.getName());

    private final Elevator elevator;
    private final DestinationQueue queue;
    private final Motor motor;
    private final Door door;
    private final Display display;
    private final List<ElevatorObserver> observers;
    private final Clock clock;
    /** Makes taking and reporting a snapshot one step, so reports never arrive out of order. */
    private final Object publishLock = new Object();

    /**
     * Creates a controller.
     *
     * @param elevator the elevator's state
     * @param queue the stops to serve
     * @param motor the motor to drive
     * @param door the doors to drive
     * @param display the display to update
     * @param observers who to notify about state changes and events
     * @param clock the source of event timestamps
     */
    public ElevatorController(Elevator elevator, DestinationQueue queue, Motor motor, Door door,
            Display display, List<ElevatorObserver> observers, Clock clock) {
        this.elevator = Objects.requireNonNull(elevator, "elevator");
        this.queue = Objects.requireNonNull(queue, "queue");
        this.motor = Objects.requireNonNull(motor, "motor");
        this.door = Objects.requireNonNull(door, "door");
        this.display = Objects.requireNonNull(display, "display");
        this.observers = List.copyOf(observers);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Accepts a command from the central controller. Safe to call from any thread.
     *
     * @param request the passenger to pick up and take to the destination
     * @throws IllegalArgumentException if a floor is outside the building or the
     *         request is already in progress
     */
    public void accept(DispatchRequest request) {
        Objects.requireNonNull(request, "request");
        if (!elevator.isValidFloor(request.pickupFloor())
                || !elevator.isValidFloor(request.destinationFloor())) {
            throw new IllegalArgumentException("Floor outside the building in request "
                    + request.requestId() + ": " + request.pickupFloor() + " -> "
                    + request.destinationFloor());
        }
        queue.add(request);
        publishStatus();
    }

    /**
     * Returns the elevator's current state with its next stops.
     *
     * @return the snapshot
     */
    public ElevatorInfo snapshot() {
        List<Integer> stops = queue.stopsInServiceOrder(elevator.currentFloor(), elevator.direction());
        return elevator.toInfo(stops);
    }

    /**
     * Does one unit of work: serves the current floor if needed, otherwise moves one floor.
     *
     * @return {@code true} if something was done, {@code false} if there is nothing to do
     * @throws InterruptedException if the thread is interrupted while the hardware works
     */
    public boolean step() throws InterruptedException {
        int floor = elevator.currentFloor();
        if (queue.hasStopAt(floor)) {
            serveFloor(floor);
            return true;
        }
        Direction direction = queue.nextDirection(floor, elevator.direction());
        if (direction == Direction.NONE) {
            becomeIdle();
            return false;
        }
        moveOneFloor(direction);
        return true;
    }

    /** Serves requests until the thread is interrupted. */
    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                if (!step()) {
                    queue.awaitWork();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        LOG.info(() -> "Elevator " + elevator.id() + " stopped");
    }

    private void moveOneFloor(Direction direction) throws InterruptedException {
        boolean departing = elevator.status() != ElevatorStatus.MOVING;
        elevator.beginMove(direction);
        if (departing) {
            publishStatus();
        }
        motor.moveOneFloor(direction);
        elevator.completeMove();
        publishStatus();
    }

    private void serveFloor(int floor) throws InterruptedException {
        elevator.stop();
        publishEvent(ElevatorEventType.ARRIVED, floor, null);
        door.open();
        elevator.openDoors();
        publishEvent(ElevatorEventType.DOORS_OPENED, floor, null);

        DestinationQueue.ServedStop served = queue.serve(floor);
        served.exited().forEach(id -> publishEvent(ElevatorEventType.PASSENGER_EXITED, floor, id));
        served.entered().forEach(id -> publishEvent(ElevatorEventType.PASSENGER_ENTERED, floor, id));

        door.close();
        elevator.closeDoors();
        publishEvent(ElevatorEventType.DOORS_CLOSED, floor, null);
        publishStatus();
    }

    private void becomeIdle() {
        boolean changed = elevator.direction() != Direction.NONE
                || elevator.status() != ElevatorStatus.IDLE;
        if (changed) {
            elevator.stop();
            elevator.clearDirection();
            publishStatus();
        }
    }

    /**
     * Reports the current state. Both the controller's thread and the REST server's
     * threads report, so the lock ensures an older state is never reported after a newer one.
     */
    private void publishStatus() {
        synchronized (publishLock) {
            ElevatorInfo info = snapshot();
            display.show(info);
            for (ElevatorObserver observer : observers) {
                notifySafely(() -> observer.statusChanged(info));
            }
        }
    }

    private void publishEvent(ElevatorEventType type, int floor, String requestId) {
        ElevatorEvent event = new ElevatorEvent(elevator.id(), type, floor, requestId, clock.instant());
        for (ElevatorObserver observer : observers) {
            notifySafely(() -> observer.eventOccurred(event));
        }
    }

    /** A failing observer, e.g. an unreachable server, must never stop the elevator. */
    private static void notifySafely(Runnable notification) {
        try {
            notification.run();
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "An observer failed", e);
        }
    }
}