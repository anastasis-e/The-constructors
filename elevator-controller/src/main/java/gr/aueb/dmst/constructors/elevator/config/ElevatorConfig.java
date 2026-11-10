package gr.aueb.dmst.constructors.elevator.config;

public class ElevatorConfig {
    private final String id;
    private final int port;
    private final int timePerFloorMs;
    private final int doorOpenTimeMs;
    private final String centralUrl;
    private final String evaluationUrl;

    public ElevatorConfig(String id, int port, int timePerFloorMs, int doorOpenTimeMs, String centralUrl, String evaluationUrl) {
        if (id == null || id.isBlank() || !id.matches("^[A-Z]$")) {
            throw new IllegalArgumentException("Invalid elevator ID. Must be a single uppercase letter.");
        }
        this.id = id;
        this.port = port;
        this.timePerFloorMs = timePerFloorMs;
        this.doorOpenTimeMs = doorOpenTimeMs;
        this.centralUrl = centralUrl;
        this.evaluationUrl = evaluationUrl;
    }

    public String getId() { return id; }
    public int getPort() { return port; }
    public int getTimePerFloorMs() { return timePerFloorMs; }
    public int getDoorOpenTimeMs() { return doorOpenTimeMs; }
    public String getCentralUrl() { return centralUrl; }
    public String getEvaluationUrl() { return evaluationUrl; }
}
