package gr.aueb.dmst.constructors.elevator.model;

import java.util.LinkedList;
import java.util.Queue;

/**
 * Manages the queue of destination floors for the elevator.
 */
public class DestinationQueue {
    private final Queue<Integer> queue;

    public DestinationQueue() {
        this.queue = new LinkedList<>();
    }

    /**
     * Adds a destination floor to the queue if it's not already included.
     */
    public void addDestination(int floor) {
        if (!queue.contains(floor)) {
            queue.add(floor);
        }
    }

    /**
     * Retrieves and removes the next destination floor.
     */
    public Integer getNextDestination() {
        return queue.poll();
    }

    /**
     * Checks if the queue is empty.
     */
    public boolean isEmpty() {
        return queue.isEmpty();
    }

    /**
     * Returns the current size of the queue.
     */
    public int size() {
        return queue.size();
    }
}
