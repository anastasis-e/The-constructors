package gr.aueb.dmst.constructors.common;

import java.net.URI;
import java.util.Objects;

/**
 * Sent by an elevator to the central controller when it starts, so the central
 * controller knows the elevator exists and where to send it commands.
 */
public record ElevatorRegistration(String elevatorId,
        URI url, // the elevator's own address, e.g. http://localhost:8101
        ElevatorInfo status) {

    /** Rejects missing fields and a status that belongs to another elevator. */
    public ElevatorRegistration {
        ElevatorIds.requireValid(elevatorId);
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(status, "status");
        if (!status.elevatorId().equals(elevatorId)) {
            throw new IllegalArgumentException("Status of elevator " + status.elevatorId()
                    + " cannot register elevator " + elevatorId);
        }
    }
}
