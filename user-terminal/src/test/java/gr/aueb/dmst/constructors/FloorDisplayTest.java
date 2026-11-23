package gr.aueb.dmst.constructors;

import gr.aueb.dmst.constructors.terminal.ui.FloorDisplay;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FloorDisplayTest {

    @Test
    void showsTerminalFloor() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        FloorDisplay display = new FloorDisplay(new PrintStream(output));

        display.showFloor(3);

        assertEquals("Terminal floor: 3" + System.lineSeparator(), output.toString());
    }
    @Test
void showsAssignedElevator() {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    FloorDisplay display = new FloorDisplay(new PrintStream(output));

    display.showAssignment("A");

    assertEquals("Take elevator: A" + System.lineSeparator(), output.toString());
}
@Test
void showsErrorMessage() {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    FloorDisplay display = new FloorDisplay(new PrintStream(output));

    display.showError("Connection failed");

    assertEquals("Error: Connection failed" + System.lineSeparator(), output.toString());
}
}