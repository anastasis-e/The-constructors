package gr.aueb.dmst.constructors.elevator.config;

import gr.aueb.dmst.constructors.common.ElevatorIds;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The operating parameters of one elevator controller, read from the command line.
 *
 * <p>Floors are numbered from {@code 0} (ground floor) to {@code floors - 1}.
 *
 * @param elevatorId the elevator's letter
 * @param host the address other subsystems use to reach this elevator
 * @param port the port of this elevator's REST interface
 * @param floors the number of floors in the building
 * @param startFloor the floor the elevator starts at
 * @param floorTravelTime the time to travel one floor
 * @param doorTime the time to open or to close the doors
 * @param centralUrl the base address of the central controller
 * @param evaluationUrl the base address of the evaluation subsystem, or {@code null} if not used
 */
public record ElevatorConfig(
        String elevatorId,
        String host,
        int port,
        int floors,
        int startFloor,
        Duration floorTravelTime,
        Duration doorTime,
        URI centralUrl,
        URI evaluationUrl) {

    /** The fewest floors a building may have. */
    public static final int MIN_FLOORS = 3;
    /** The most floors a building may have. */
    public static final int MAX_FLOORS = 200;

    /** How to run the program, shown when the arguments are wrong. */
    public static final String USAGE = """
            Usage: java -jar elevator-controller.jar --id <A-T> [options]
              --id <letter>          elevator letter (required)
              --port <n>             HTTP port (default: 8100 + letter position, e.g. A=8101)
              --host <name>          address other subsystems use to reach us (default: localhost)
              --floors <n>           number of floors, 3-200 (default: 10)
              --start <floor>        starting floor (default: 0)
              --floor-time-ms <ms>   travel time per floor (default: 1000)
              --door-time-ms <ms>    time to open or close the doors (default: 1500)
              --central <url>        central controller (default: http://localhost:8080)
              --evaluation <url>     evaluation subsystem (optional)
            """;

    private static final Set<String> OPTIONS = Set.of("--id", "--port", "--host", "--floors",
            "--start", "--floor-time-ms", "--door-time-ms", "--central", "--evaluation");

    /**
     * Validates the parameters.
     *
     * @throws NullPointerException if a required parameter is {@code null}
     * @throws IllegalArgumentException if a parameter is out of range
     */
    public ElevatorConfig {
        ElevatorIds.requireValid(elevatorId);
        Objects.requireNonNull(host, "host");
        if (host.isBlank()) {
            throw new IllegalArgumentException("host must not be blank");
        }
        if (port < 1 || port > 65_535) {
            throw new IllegalArgumentException("port must be between 1 and 65535, got: " + port);
        }
        if (floors < MIN_FLOORS || floors > MAX_FLOORS) {
            throw new IllegalArgumentException("floors must be between " + MIN_FLOORS
                    + " and " + MAX_FLOORS + ", got: " + floors);
        }
        if (startFloor < 0 || startFloor >= floors) {
            throw new IllegalArgumentException("start floor must be between 0 and "
                    + (floors - 1) + ", got: " + startFloor);
        }
        requirePositive(floorTravelTime, "floor travel time");
        requirePositive(doorTime, "door time");
        Objects.requireNonNull(centralUrl, "centralUrl");
    }

    /**
     * Reads the parameters from command-line arguments, using defaults for those not given.
     *
     * @param args pairs of option and value, e.g. {@code --id A --floors 20}
     * @return the parameters
     * @throws IllegalArgumentException if an option is unknown, repeated, missing its
     *         value or has an invalid value, or if {@code --id} is missing
     */
    public static ElevatorConfig fromArgs(String... args) {
        Map<String, String> options = parse(args);
        String id = options.get("--id");
        if (id == null) {
            throw new IllegalArgumentException("Missing required option --id");
        }
        ElevatorIds.requireValid(id);
        int defaultPort = 8100 + (id.charAt(0) - 'A' + 1);
        String evaluation = options.get("--evaluation");
        return new ElevatorConfig(
                id,
                options.getOrDefault("--host", "localhost"),
                intOption(options, "--port", defaultPort),
                intOption(options, "--floors", 10),
                intOption(options, "--start", 0),
                Duration.ofMillis(intOption(options, "--floor-time-ms", 1000)),
                Duration.ofMillis(intOption(options, "--door-time-ms", 1500)),
                url(options.getOrDefault("--central", "http://localhost:8080")),
                evaluation == null ? null : url(evaluation));
    }

    /**
     * Returns the lowest floor of the building.
     *
     * @return always {@code 0}
     */
    public int lowestFloor() {
        return 0;
    }

    /**
     * Returns the highest floor of the building.
     *
     * @return {@code floors - 1}
     */
    public int highestFloor() {
        return floors - 1;
    }

    /**
     * Returns the address other subsystems use to reach this elevator.
     *
     * @return e.g. {@code http://localhost:8101}
     */
    public URI selfUrl() {
        return URI.create("http://" + host + ":" + port);
    }

    private static Map<String, String> parse(String... args) {
        Map<String, String> options = new HashMap<>();
        for (int i = 0; i < args.length; i += 2) {
            String option = args[i];
            if (!OPTIONS.contains(option)) {
                throw new IllegalArgumentException("Unknown option: " + option);
            }
            if (i + 1 >= args.length) {
                throw new IllegalArgumentException("Missing value for " + option);
            }
            if (options.put(option, args[i + 1]) != null) {
                throw new IllegalArgumentException("Option given twice: " + option);
            }
        }
        return options;
    }

    private static int intOption(Map<String, String> options, String option, int defaultValue) {
        String value = options.get(option);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(option + " must be a whole number, got: " + value, e);
        }
    }

    private static URI url(String value) {
        try {
            URI uri = new URI(value);
            boolean http = "http".equals(uri.getScheme()) || "https".equals(uri.getScheme());
            if (!http || uri.getHost() == null) {
                throw new IllegalArgumentException("Not an http(s) address: " + value);
            }
            return uri;
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Not a valid address: " + value, e);
        }
    }

    private static void requirePositive(Duration duration, String name) {
        Objects.requireNonNull(duration, name);
        if (duration.isNegative() || duration.isZero()) {
            throw new IllegalArgumentException(name + " must be positive, got: " + duration);
        }
    }
}