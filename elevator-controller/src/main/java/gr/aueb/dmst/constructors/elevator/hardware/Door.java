package gr.aueb.dmst.constructors.elevator.hardware;

/**
 * Represents the door component of the elevator.
 */
public class Door {
    private boolean open;

    public Door() {
        this.open = false; // Closed by default
    }

    public void openDoor() {
        this.open = true;
    }

    public void closeDoor() {
        this.open = false;
    }

    public boolean isOpen() {
        return open;
    }
}
