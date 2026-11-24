package gr.aueb.dmst.constructors.terminal.service;

import gr.aueb.dmst.constructors.terminal.api.CentralClient;
import gr.aueb.dmst.constructors.terminal.ui.FloorDisplay;
import gr.aueb.dmst.constructors.terminal.ui.RequestInput;
import java.io.IOException;

/** Coordinates input, REST requests and the assigned-elevator display. */
public final class UserTerminal {
    private final int sourceFloor;
    private final RequestInput input;
    private final FloorDisplay display;
    private final CentralClient client;

    public UserTerminal(int sourceFloor, RequestInput input,
                        FloorDisplay display, CentralClient client) {
        this.sourceFloor = sourceFloor;
        this.input = input;
        this.display = display;
        this.client = client;
    }

    /** Keeps accepting destinations until the user types q or closes input. */
    public void run() {
        display.showFloor(sourceFloor);
        while (true) {
            Integer destination = input.readDestination(sourceFloor);
            if (destination == null) {
                return;
            }
            try {
                String elevatorId = client.requestElevator(sourceFloor, destination);
                display.showAssignment(elevatorId);
            } catch (IOException ex) {
                display.showError("Connection/request failed: " + ex.getMessage());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                display.showError("Request interrupted");
                return;
            }
        }
    }
}
