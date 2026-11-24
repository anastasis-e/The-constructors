package gr.aueb.dmst.constructors.elevator.service;

import gr.aueb.dmst.constructors.elevator.hardware.Motor;
import gr.aueb.dmst.constructors.elevator.hardware.Door;
import gr.aueb.dmst.constructors.elevator.hardware.Display;
import gr.aueb.dmst.constructors.elevator.model.Elevator;
import gr.aueb.dmst.constructors.elevator.model.DestinationQueue;

/**
 * Controls the core movement and operational logic of the elevator.
 */
public class ElevatorController {
    private final Elevator elevator;
    private final DestinationQueue destinationQueue;
    private final Motor motor;
    private final Door door;
    private final Display display;

    /**
     * Constructs a new ElevatorController with the required components.
     */
    public ElevatorController(Elevator elevator, DestinationQueue destinationQueue, Motor motor, Door door, Display display) {
        this.elevator = elevator;
        this.destinationQueue = destinationQueue;
        this.motor = motor;
        this.door = door;
        this.display = display;
    }

    /**
     * Requests the elevator to move to a specific target floor.
     *
     * @param targetFloor the floor requested
     */
    public void requestFloor(int targetFloor) {
        destinationQueue.addDestination(targetFloor);
        System.out.println("[ElevatorController] Floor requested: " + targetFloor);
    }

    /**
     * Processes the next destination in the queue.
     */
    public void step() {
        if (!destinationQueue.isEmpty()) {
            Integer nextFloor = destinationQueue.getNextDestination();
            if (nextFloor != null) {
                moveToFloor(nextFloor);
            }
        }
    }

    private void moveToFloor(int targetFloor) {
        motor.start();
        int current = elevator.getCurrentFloor();

        while (current != targetFloor) {
            if (current < targetFloor) {
                current++;
            } else {
                current--;
            }
            elevator.setCurrentFloor(current);
            display.showFloor(current);
        }

        motor.stop();
        door.openDoor();
        // Here doors would close after a delay in a full simulation
    }
}
