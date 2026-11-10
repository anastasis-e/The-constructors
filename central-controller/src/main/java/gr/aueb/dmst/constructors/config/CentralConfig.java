
package gr.aueb.dmst.constructors.config;

public class CentralConfig {

    private final int port;
    private final int elevators;
    private final int floors;
    private final String strategy;

    public CentralConfig(int port, int elevators, int floors, String strategy) {

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException(
                    "Port must be between 1 and 65535.");
        }

        if (elevators < 2 || elevators > 20) {
            throw new IllegalArgumentException(
                    "Elevators must be between 2 and 20.");
        }

        if (floors < 3 || floors > 200) {
            throw new IllegalArgumentException(
                    "Floors must be between 3 and 200.");
        }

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
