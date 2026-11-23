package gr.aueb.dmst.constructors.terminal.ui;

import java.io.PrintStream;

/** Displays terminal information and the elevator assigned by Central. */
public final class FloorDisplay {
    private final PrintStream out;

    public FloorDisplay(PrintStream out) {
        this.out = out;
    }

    public void showFloor(int floor) {
        out.println("Terminal floor: " + floor);
    }

    public void showAssignment(String elevatorId) {
        out.println("Take elevator: " + elevatorId);
    }

    public void showError(String message) {
        out.println("Error: " + message);
    }
}
