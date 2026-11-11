package gr.aueb.dmst.constructors.terminal;

import gr.aueb.dmst.constructors.terminal.api.CentralClient;
import gr.aueb.dmst.constructors.terminal.service.UserTerminal;
import gr.aueb.dmst.constructors.terminal.ui.FloorDisplay;
import gr.aueb.dmst.constructors.terminal.ui.RequestInput;
import java.net.URI;
import java.util.Scanner;

/** Starts a floor terminal and connects it to the central controller. */
public final class UserTerminalApp {
    private UserTerminalApp() { }

    public static void main(String[] args) {
        Integer floor = null;
        String centralUrl = null;
        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--floor" -> floor = Integer.parseInt(args[++i]);
                    case "--central" -> centralUrl = args[++i];
                    default -> throw new IllegalArgumentException("Unknown argument: " + args[i]);
                }
            }
            if (floor == null || floor < 0 || centralUrl == null || centralUrl.isBlank()) {
                throw new IllegalArgumentException("Missing/invalid --floor or --central");
            }
            URI central = URI.create(centralUrl);
            if (!"http".equalsIgnoreCase(central.getScheme())
                    && !"https".equalsIgnoreCase(central.getScheme())) {
                throw new IllegalArgumentException("Central URL must use http or https");
            }
            Scanner scanner = new Scanner(System.in);
            new UserTerminal(floor, new RequestInput(scanner),
                    new FloorDisplay(System.out), new CentralClient(central)).run();
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException ex) {
            System.err.println("Error: " + ex.getMessage());
            System.err.println("Usage: --floor 3 --central http://localhost:8080");
        }
    }
}
