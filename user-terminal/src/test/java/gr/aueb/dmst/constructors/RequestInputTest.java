package gr.aueb.dmst.constructors;

import gr.aueb.dmst.constructors.ui.RequestInput;
import org.junit.jupiter.api.Test;

import java.util.Scanner;
import gr.aueb.dmst.constructors.ui.FloorDisplay;
import java.io.ByteArrayOutputStream;import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNull;
class RequestInputTest {

    @Test
    void acceptsValidDestination() {
        Scanner scanner = new Scanner("8\n");
        RequestInput input = new RequestInput(scanner);

        Integer result = input.readDestination(3);

        assertEquals(8, result);
    }
    @Test
void rejectsSameFloorAndAcceptsNextInput() {
    Scanner scanner = new Scanner("3\n8\n");
    RequestInput input = new RequestInput(scanner);

    Integer result = input.readDestination(3);

    assertEquals(8, result);
}
@Test
void rejectsLettersAndAcceptsNextInput() {
    Scanner scanner = new Scanner("abc\n8\n");
    RequestInput input = new RequestInput(scanner);

    Integer result = input.readDestination(3);

    assertEquals(8, result);
}
@Test
void quitsWhenUserTypesQ() {
    Scanner scanner = new Scanner("q\n");
    RequestInput input = new RequestInput(scanner);

    Integer result = input.readDestination(3);

    assertNull(result);
}
@Test
void rejectsNegativeFloorAndAcceptsNextInput() {
    Scanner scanner = new Scanner("-2\n8\n");
    RequestInput input = new RequestInput(scanner);

    Integer result = input.readDestination(3);

    assertEquals(8, result);
}
@Test
void rejectsEmptyInputAndAcceptsNextInput() {
    Scanner scanner = new Scanner("\n8\n");
    RequestInput input = new RequestInput(scanner);

    Integer result = input.readDestination(3);

    assertEquals(8, result);
}
@Test
void returnsNullWhenInputEnds() {
    Scanner scanner = new Scanner("");
    RequestInput input = new RequestInput(scanner);

    Integer result = input.readDestination(3);

    assertNull(result);
}
@Test 
void floorDisplayShowsErrorMessage() {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    FloorDisplay display = new FloorDisplay(new PrintStream(output));
    display.showError("Connection failed");
    assertEquals("Error: Connection failed" + System.lineSeparator(), output.toString())
}
}


