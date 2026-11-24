package gr.aueb.dmst.constructors.elevator.api;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ElevatorServer functionality.
 */
public class ElevatorServerTest {

    @Test
    public void testServerInitialization() {
        ElevatorServer server = new ElevatorServer(0); // Port 0 for dynamic test allocation
        assertNotNull(server, "ElevatorServer instance should be successfully created");
    }
}
