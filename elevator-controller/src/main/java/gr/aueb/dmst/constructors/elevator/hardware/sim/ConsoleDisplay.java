package gr.aueb.dmst.constructors.elevator.hardware.sim;

import gr.aueb.dmst.constructors.common.ElevatorInfo;
import gr.aueb.dmst.constructors.elevator.hardware.Display;
import java.io.PrintStream;
import java.util.Objects;

/** A display that prints the elevator's state as one line of text. */
public final class ConsoleDisplay implements Display {

    private final PrintStream out;

    /**
     * Creates a display.
     *
     * @param out where to print, usually {@code System.out}
     */
    public ConsoleDisplay(PrintStream out) {
        this.out = Objects.requireNonNull(out, "out");
    }

    @Override
    public void show(ElevatorInfo info) {
        out.println(format(info));
    }

    /**
     * Formats a state as the line this display prints.
     *
     * @param info the state
     * @return e.g. {@code Elevator A | floor 4 | DOWN | MOVING | doors CLOSED | next stops [2, 0]}
     */
    public static String format(ElevatorInfo info) {
        return "Elevator " + info.elevatorId()
                + " | floor " + info.currentFloor()
                + " | " + info.direction()
                + " | " + info.status()
                + " | doors " + info.doorStatus()
                + " | next stops " + info.nextStops();
    }
}