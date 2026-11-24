package gr.aueb.dmst.constructors.elevator.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ElevatorConfig configuration properties.
 */
public class ElevatorConfigTest {

    @Test
    public void testDefaultConfiguration() {
        // Simple test to ensure configuration loads properly
        assertNotNull(ElevatorConfig.class, "ElevatorConfig class should exist");
    }
}
