package gr.aueb.dmst.constructors.elevator.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class ElevatorConfigTest {

    // Only --id is required; every other option has a default.
    @Test
    void onlyIdIsRequired() {
        ElevatorConfig config = ElevatorConfig.fromArgs("--id", "B");

        assertEquals("B", config.elevatorId());
        assertEquals("localhost", config.host());
        assertEquals(8102, config.port());
        assertEquals(10, config.floors());
        assertEquals(0, config.startFloor());
        assertEquals(Duration.ofMillis(1000), config.floorTravelTime());
        assertEquals(Duration.ofMillis(1500), config.doorTime());
        assertEquals(URI.create("http://localhost:8080"), config.centralUrl());
        assertNull(config.evaluationUrl());
    }

    // Every command-line option is read correctly.
    @Test
    void readsEveryOption() {
        ElevatorConfig config = ElevatorConfig.fromArgs("--id", "C", "--port", "9000",
                "--host", "192.168.1.5", "--floors", "20", "--start", "7",
                "--floor-time-ms", "200", "--door-time-ms", "300",
                "--central", "http://central:8080", "--evaluation", "http://eval:8090");

        assertEquals(9000, config.port());
        assertEquals(20, config.floors());
        assertEquals(7, config.startFloor());
        assertEquals(Duration.ofMillis(200), config.floorTravelTime());
        assertEquals(Duration.ofMillis(300), config.doorTime());
        assertEquals(URI.create("http://central:8080"), config.centralUrl());
        assertEquals(URI.create("http://eval:8090"), config.evaluationUrl());
        assertEquals(URI.create("http://192.168.1.5:9000"), config.selfUrl());
    }

    // Floors are numbered from 0 (ground floor).
    @Test
    void floorsAreNumberedFromZero() {
        ElevatorConfig config = ElevatorConfig.fromArgs("--id", "A", "--floors", "20");

        assertEquals(0, config.lowestFloor());
        assertEquals(19, config.highestFloor());
    }

    // The limits of the specification (floors, elevators) are accepted.
    @Test
    void acceptsTheLimitsOfTheSpecification() {
        assertEquals(3, ElevatorConfig.fromArgs("--id", "A", "--floors", "3").floors());
        assertEquals(200, ElevatorConfig.fromArgs("--id", "A", "--floors", "200").floors());
    }

    // A missing or invalid elevator id is rejected.
    @Test
    void rejectsMissingOrInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> ElevatorConfig.fromArgs("--floors", "5"));
        assertThrows(IllegalArgumentException.class, () -> ElevatorConfig.fromArgs("--id", "a"));
    }

    // Unknown options or options without a value are rejected.
    @Test
    void rejectsMalformedArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> ElevatorConfig.fromArgs("--id", "A", "--colour", "red"));
        assertThrows(IllegalArgumentException.class, () -> ElevatorConfig.fromArgs("--id", "A", "--port"));
        assertThrows(IllegalArgumentException.class,
                () -> ElevatorConfig.fromArgs("--id", "A", "--id", "B"));
        assertThrows(IllegalArgumentException.class,
                () -> ElevatorConfig.fromArgs("--id", "A", "--floors", "ten"));
    }

    // Numbers outside the allowed range are rejected.
    @Test
    void rejectsValuesOutOfRange() {
        assertThrows(IllegalArgumentException.class,
                () -> ElevatorConfig.fromArgs("--id", "A", "--floors", "2"));
        assertThrows(IllegalArgumentException.class,
                () -> ElevatorConfig.fromArgs("--id", "A", "--floors", "201"));
        assertThrows(IllegalArgumentException.class,
                () -> ElevatorConfig.fromArgs("--id", "A", "--start", "10"));
        assertThrows(IllegalArgumentException.class,
                () -> ElevatorConfig.fromArgs("--id", "A", "--port", "70000"));
        assertThrows(IllegalArgumentException.class,
                () -> ElevatorConfig.fromArgs("--id", "A", "--floor-time-ms", "0"));
    }

    // Invalid central or evaluation addresses are rejected.
    @Test
    void rejectsInvalidAddresses() {
        assertThrows(IllegalArgumentException.class,
                () -> ElevatorConfig.fromArgs("--id", "A", "--central", "not a url"));
        assertThrows(IllegalArgumentException.class,
                () -> ElevatorConfig.fromArgs("--id", "A", "--evaluation", "ftp://eval"));
    }
}