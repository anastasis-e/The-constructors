package gr.aueb.dmst.constructors.elevator.hardware;

/**
 * Represents the display component showing the current floor.
 */
public class Display {
    private int currentFloor;

    public Display() {
        this.currentFloor = 1;
    }

    public void showFloor(int floor) {
        this.currentFloor = floor;
    }

    public int getCurrentFloor() {
        return currentFloor;
    }
}
