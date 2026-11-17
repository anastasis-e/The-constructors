package gr.aueb.dmst.constructors.ui;
import static org.junit.jupiter.api.Assertions.assertEquals;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.Test;
class FloorDisplayTest {
    @Test
    void showsErrorMessage() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        FloorDisplay display = new FloorDisplay(new PrintStream(output));
        display.showError("Connection failed");
        assertEquals("Error: Connection failed" + System.lineSeparator(), output.toString());
    }
}
