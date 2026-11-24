package gr.aueb.dmst.constructors.elevator.hardware.sim;

import java.time.Duration;
import java.util.Objects;

/** Validation shared by the simulated hardware. */
final class SimulatedTimes {

    private SimulatedTimes() {
        // Utility class, not meant to be instantiated
    }

    static Duration requirePositive(Duration duration, String name) {
        Objects.requireNonNull(duration, name);
        if (duration.isNegative() || duration.isZero()) {
            throw new IllegalArgumentException(name + " must be positive, got: " + duration);
        }
        return duration;
    }
}