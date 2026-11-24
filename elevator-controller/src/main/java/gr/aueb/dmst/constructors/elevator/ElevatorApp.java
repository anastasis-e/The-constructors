package gr.aueb.dmst.constructors.elevator;

import gr.aueb.dmst.constructors.common.ElevatorRegistration;
import gr.aueb.dmst.constructors.elevator.api.CentralClient;
import gr.aueb.dmst.constructors.elevator.api.ElevatorServer;
import gr.aueb.dmst.constructors.elevator.api.EvaluationClient;
import gr.aueb.dmst.constructors.elevator.config.ElevatorConfig;
import gr.aueb.dmst.constructors.elevator.hardware.sim.ConsoleDisplay;
import gr.aueb.dmst.constructors.elevator.hardware.sim.SimulatedDoor;
import gr.aueb.dmst.constructors.elevator.hardware.sim.SimulatedMotor;
import gr.aueb.dmst.constructors.elevator.model.DestinationQueue;
import gr.aueb.dmst.constructors.elevator.model.Elevator;
import gr.aueb.dmst.constructors.elevator.service.ElevatorController;
import gr.aueb.dmst.constructors.elevator.service.ElevatorObserver;
import java.io.IOException;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Starts one elevator controller from the command line.
 *
 * <p>Example: {@code java -jar elevator-controller.jar --id A --floors 20}.
 * The class only connects the parts; all logic lives in the other classes.
 */
public final class ElevatorApp {

    private static final Logger LOG = Logger.getLogger(ElevatorApp.class.getName());

    private ElevatorApp() {
        // Entry point only, not meant to be instantiated
    }

    /**
     * Reads the parameters, starts the REST server, registers with the central
     * controller and starts serving requests.
     *
     * @param args the command-line options, see {@link ElevatorConfig#USAGE}
     * @throws IOException if the REST server cannot start
     */
    public static void main(String[] args) throws IOException {
        ElevatorConfig config;
        try {
            config = ElevatorConfig.fromArgs(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.print(ElevatorConfig.USAGE);
            System.exit(2);
            return;
        }

        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        CentralClient central = new CentralClient(http, config.centralUrl(), config.elevatorId());
        List<ElevatorObserver> observers = new ArrayList<>(List.of(central));
        EvaluationClient evaluation = null;
        if (config.evaluationUrl() != null) {
            evaluation = new EvaluationClient(http, config.evaluationUrl());
            observers.add(evaluation);
        }

        Elevator elevator = new Elevator(config.elevatorId(), config.startFloor(),
                config.lowestFloor(), config.highestFloor());
        ElevatorController controller = new ElevatorController(elevator, new DestinationQueue(),
                new SimulatedMotor(config.floorTravelTime()), new SimulatedDoor(config.doorTime()),
                new ConsoleDisplay(System.out), observers, Clock.systemUTC());

        ElevatorServer server = new ElevatorServer(config.port(), controller);
        server.start();
        System.out.printf("Elevator %s listening on %s%n", config.elevatorId(), config.selfUrl());

        // Queued before any status update, so the central controller hears about us first
        central.register(new ElevatorRegistration(config.elevatorId(), config.selfUrl(),
                        controller.snapshot()))
                .thenAccept(registered -> {
                    if (!registered) {
                        LOG.warning(() -> "Could not register with " + config.centralUrl());
                    }
                });

        Thread worker = new Thread(controller, "elevator-" + config.elevatorId());
        worker.start();

        EvaluationClient evaluationToClose = evaluation;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            worker.interrupt();
            server.stop();
            central.close();
            if (evaluationToClose != null) {
                evaluationToClose.close();
            }
        }));
    }
}