package gr.aueb.dmst.constructors.terminal.ui;

import java.util.Scanner;

/** Reads and validates a passenger's destination floor from the console. */
public final class RequestInput {
    private final Scanner scanner;

    public RequestInput(Scanner scanner) {
        this.scanner = scanner;
    }

    /** Returns null when the passenger types q or input ends. */
    public Integer readDestination(int sourceFloor) {
        while (true) {
            System.out.print("Destination floor (q to quit): ");
            if (!scanner.hasNextLine()) {
                return null;
            }
            String value = scanner.nextLine().trim();
            if (value.equalsIgnoreCase("q")) {
                return null;
            }
            try {
                int floor = Integer.parseInt(value);
                if (floor < 0) {
                    System.out.println("Floor must be zero or greater.");
                } else if (floor == sourceFloor) {
                    System.out.println("Choose a different floor.");
                } else {
                    return floor;
                }
            } catch (NumberFormatException ex) {
                System.out.println("Enter a whole-number floor or q.");
            }
        }
    }
}
