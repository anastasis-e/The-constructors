package gr.aueb.dmst.constructors.central.monitoring;

import gr.aueb.dmst.constructors.central.client.ElevatorClient;
import gr.aueb.dmst.constructors.central.registry.ElevatorRegistry;
import gr.aueb.dmst.constructors.common.*;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class ElevatorMonitorTest {
@Test
void shouldRetrieveElevatorStatus() throws Exception {
    ElevatorInfo status = new ElevatorInfo(
            "A", 0, 0, Direction.NONE,
            DoorStatus.CLOSED, List.of());

    ElevatorRegistration elevator = new ElevatorRegistration(
            "A", URI.create("http://localhost:8101"), status);

    ElevatorClient client = new ElevatorClient() {
        @Override
        public ElevatorInfo getStatus(ElevatorRegistration registration) {
            return status;
        }
    };

    ElevatorRegistry registry = new ElevatorRegistry();
    registry.register(elevator);

    ElevatorMonitor monitor = new ElevatorMonitor(registry, client);

    assertEquals(status, monitor.retrieveStatus(elevator));
}
@Test
void shouldMarkElevatorOutOfServiceOnFailure() throws Exception {
    ElevatorInfo status = new ElevatorInfo(
            "A", 0, 0, Direction.NONE,
            DoorStatus.CLOSED, List.of());

    ElevatorRegistration elevator = new ElevatorRegistration(
            "A", URI.create("http://localhost:8101"), status);

    ElevatorClient client = new ElevatorClient() {
        @Override
        public ElevatorInfo getStatus(ElevatorRegistration registration)
                throws IOException {
            throw new IOException("Connection failed");
        }
    };

    ElevatorRegistry registry = new ElevatorRegistry();
    registry.register(elevator);

    ElevatorMonitor monitor = new ElevatorMonitor(registry, client);
    monitor.checkElevator(elevator);

    assertFalse(registry.isAvailable("A"));
}@Test
void shouldRecoverElevatorAfterCommunicationFailure() throws Exception {
    ElevatorInfo status = new ElevatorInfo(
            "A", 0, 0, Direction.NONE,
            DoorStatus.CLOSED, List.of());

    ElevatorRegistration elevator = new ElevatorRegistration(
            "A", URI.create("http://localhost:8101"), status);

    ElevatorClient client = new ElevatorClient() {
        private boolean firstCall = true;

        @Override
        public ElevatorInfo getStatus(ElevatorRegistration registration)
                throws IOException {
            if (firstCall) {
                firstCall = false;
                throw new IOException("Connection failed");
            }
            return status;
        }
    };

    ElevatorRegistry registry = new ElevatorRegistry();
    registry.register(elevator);

    ElevatorMonitor monitor = new ElevatorMonitor(registry, client);

    monitor.checkElevator(elevator);
    assertFalse(registry.isAvailable("A"));

    monitor.checkElevator(elevator);
    assertTrue(registry.isAvailable("A"));
}
@Test
void shouldKeepUnavailableElevatorOutOfService() throws Exception {
    ElevatorInfo status = new ElevatorInfo(
            "A", 0, 0, Direction.NONE,
            DoorStatus.CLOSED, List.of());

    ElevatorRegistration elevator = new ElevatorRegistration(
            "A", URI.create("http://localhost:8101"), status);

    ElevatorClient client = new ElevatorClient() {
        private boolean firstCall = true;

        @Override
        public ElevatorInfo getStatus(ElevatorRegistration registration)
                throws IOException {
            if (firstCall) {
                firstCall = false;
                throw new IOException("Connection failed");
            }
            return status;
        }
    };

    ElevatorRegistry registry = new ElevatorRegistry();
    registry.register(elevator);
    registry.updateAvailability("A", ElevatorStatus.OUT_OF_SERVICE);

    ElevatorMonitor monitor = new ElevatorMonitor(registry, client);

    monitor.checkElevator(elevator);
    monitor.checkElevator(elevator);

    assertFalse(registry.isAvailable("A"));
}
@Test
void shouldRejectInvalidMonitoringInterval() {
    ElevatorRegistry registry = new ElevatorRegistry();
    ElevatorClient client = new ElevatorClient();
    ElevatorMonitor monitor = new ElevatorMonitor(registry, client);

    try {
        assertThrows(IllegalArgumentException.class,
                () -> monitor.startMonitoring(0));

        assertThrows(IllegalArgumentException.class,
                () -> monitor.startMonitoring(-1));
    } finally {
        monitor.stopMonitoring();
    }
}
@Test
void shouldCheckAllRegisteredElevators() throws InterruptedException {
    ElevatorInfo statusA = new ElevatorInfo(
            "A", 0, 0, Direction.NONE, DoorStatus.CLOSED, List.of());

    ElevatorInfo statusB = new ElevatorInfo(
            "B", 1, 1, Direction.NONE, DoorStatus.CLOSED, List.of());

    ElevatorRegistry registry = new ElevatorRegistry();

    registry.register(new ElevatorRegistration(
            "A", URI.create("http://localhost:8101"), statusA));

    registry.register(new ElevatorRegistration(
            "B", URI.create("http://localhost:8102"), statusB));

    ElevatorClient client = new ElevatorClient() {
        @Override
        public ElevatorInfo getStatus(ElevatorRegistration elevator)
                throws IOException {
            throw new IOException("Connection failed");
        }
    };

    ElevatorMonitor monitor = new ElevatorMonitor(registry, client);

    try {
        monitor.checkAllElevators();

        assertFalse(registry.isAvailable("A"));
        assertFalse(registry.isAvailable("B"));
    } finally {
        monitor.stopMonitoring();
    }
}
@Test
void shouldMonitorElevatorsPeriodically() throws InterruptedException {
    ElevatorInfo status = new ElevatorInfo(
            "A", 0, 0, Direction.NONE, DoorStatus.CLOSED, List.of());

    ElevatorRegistry registry = new ElevatorRegistry();

    registry.register(new ElevatorRegistration(
            "A", URI.create("http://localhost:8101"), status));

    CountDownLatch latch = new CountDownLatch(2);

    ElevatorClient client = new ElevatorClient() {
        @Override
        public ElevatorInfo getStatus(ElevatorRegistration elevator) {
            latch.countDown();
            return status;
        }
    };

    ElevatorMonitor monitor = new ElevatorMonitor(registry, client);

    try {
        monitor.startMonitoring(1);

        assertTrue(latch.await(5, TimeUnit.SECONDS));
    } finally {
        monitor.stopMonitoring();
    }
}
@Test
void shouldRejectDuplicateMonitoringStart() {
    ElevatorRegistry registry = new ElevatorRegistry();
    ElevatorClient client = new ElevatorClient();
    ElevatorMonitor monitor = new ElevatorMonitor(registry, client);

    try {
        monitor.startMonitoring(1);

        assertThrows(IllegalStateException.class,
                () -> monitor.startMonitoring(1));
    } finally {
        monitor.stopMonitoring();
    }
}
@Test
void shouldRejectMonitoringRestartAfterStop() {
    ElevatorRegistry registry = new ElevatorRegistry();
    ElevatorClient client = new ElevatorClient();
    ElevatorMonitor monitor = new ElevatorMonitor(registry, client);

    try {
        monitor.startMonitoring(1);
    } finally {
        monitor.stopMonitoring();
    }

    assertThrows(IllegalStateException.class,
            () -> monitor.startMonitoring(1));
}
@Test
void shouldInterruptActiveMonitoring() throws InterruptedException {
    ElevatorInfo status = new ElevatorInfo(
            "A", 0, 0, Direction.NONE, DoorStatus.CLOSED, List.of());

    ElevatorRegistry registry = new ElevatorRegistry();

    registry.register(new ElevatorRegistration(
            "A", URI.create("http://localhost:8101"), status));

    CountDownLatch started = new CountDownLatch(1);
    CountDownLatch interrupted = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);

    ElevatorClient client = new ElevatorClient() {
        @Override
        public ElevatorInfo getStatus(ElevatorRegistration elevator)
                throws InterruptedException {
            started.countDown();

            try {
                release.await();
                return status;
            } catch (InterruptedException ex) {
                interrupted.countDown();
                throw ex;
            }
        }
    };

    ElevatorMonitor monitor = new ElevatorMonitor(registry, client);

    try {
        monitor.startMonitoring(1);
        assertTrue(started.await(5, TimeUnit.SECONDS));

        monitor.stopMonitoring();

        assertTrue(interrupted.await(5, TimeUnit.SECONDS));
    } finally {
        release.countDown();
        monitor.stopMonitoring();
    }
}
}