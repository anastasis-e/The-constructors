
package gr.aueb.dmst.constructors.central.config;

/**
 * Stores and validates the configuration of the Central Controller.
 * Contains the server port, number of elevators, floors and dispatch strategy.
 */
public class CentralConfig {

    // Configuration values used when starting the Central Controller.
    private final int port;
    private final int elevators;
    private final int floors;
    private final String strategy;

    /**
     * Creates a configuration after checking that all values are valid.
     *
     * @param port server port
     * @param elevators number of elevators
     * @param floors number of floors
     * @param strategy dispatch strategy
     */
    public CentralConfig(int port, int elevators, int floors, String strategy) {

        // Check that the port is within the valid range.
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException(
                    "Port must be between 1 and 65535.");
        }

        // The system supports between 2 and 20 elevators.
        if (elevators < 2 || elevators > 20) {
            throw new IllegalArgumentException(
                    "Elevators must be between 2 and 20.");
        }

        // The system supports between 3 and 200 floors.
        if (floors < 3 || floors > 200) {
            throw new IllegalArgumentException(
                    "Floors must be between 3 and 200.");
        }

        // Currently, only the smart dispatch strategy is supported.
        if (strategy == null || !strategy.equals("smart")) {
            throw new IllegalArgumentException(
                    "Strategy must be 'smart'.");
        }

        this.port = port;
        this.elevators = elevators;
        this.floors = floors;
        this.strategy = strategy;
    }

    public int getPort() {
        return port;
    }

    public int getElevators() {
        return elevators;
    }

    public int getFloors() {
        return floors;
    }

    public String getStrategy() {
        return strategy;
    }
}
