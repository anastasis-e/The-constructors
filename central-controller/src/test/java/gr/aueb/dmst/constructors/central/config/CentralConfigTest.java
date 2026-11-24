package gr.aueb.dmst.constructors.central.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CentralConfigTest {

    @Test
    void shouldCreateValidConfiguration() {
        CentralConfig config = new CentralConfig(8080, 5, 10, "smart");

        assertEquals(8080, config.getPort());
        assertEquals(5, config.getElevators());
        assertEquals(10, config.getFloors());
        assertEquals("smart", config.getStrategy());
    }

    @Test
    void shouldAcceptMinimumValues() {
        CentralConfig config = new CentralConfig(1, 2, 3, "smart");

        assertEquals(1, config.getPort());
        assertEquals(2, config.getElevators());
        assertEquals(3, config.getFloors());
    }

    @Test
    void shouldAcceptMaximumValues() {
        CentralConfig config = new CentralConfig(65535, 20, 200, "smart");

        assertEquals(65535, config.getPort());
        assertEquals(20, config.getElevators());
        assertEquals(200, config.getFloors());
    }

    @Test
    void shouldRejectInvalidPort() {
        assertThrows(IllegalArgumentException.class,
                () -> new CentralConfig(0, 5, 10, "smart"));

        assertThrows(IllegalArgumentException.class,
                () -> new CentralConfig(65536, 5, 10, "smart"));
    }

    @Test
    void shouldRejectInvalidNumberOfElevators() {
        assertThrows(IllegalArgumentException.class,
                () -> new CentralConfig(8080, 1, 10, "smart"));

        assertThrows(IllegalArgumentException.class,
                () -> new CentralConfig(8080, 21, 10, "smart"));
    }

    @Test
    void shouldRejectInvalidNumberOfFloors() {
        assertThrows(IllegalArgumentException.class,
                () -> new CentralConfig(8080, 5, 2, "smart"));

        assertThrows(IllegalArgumentException.class,
                () -> new CentralConfig(8080, 5, 201, "smart"));
    }

    @Test
    void shouldRejectUnsupportedStrategy() {
        assertThrows(IllegalArgumentException.class,
                () -> new CentralConfig(8080, 5, 10, "nearest"));
    }

    @Test
    void shouldRejectNullStrategy() {
        assertThrows(IllegalArgumentException.class,
                () -> new CentralConfig(8080, 5, 10, null));
    }
}