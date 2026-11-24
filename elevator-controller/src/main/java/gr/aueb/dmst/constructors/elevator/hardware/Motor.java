package gr.aueb.dmst.constructors.elevator.hardware;

/**
 * Represents the motor component of the elevator.
 */
public class Motor {
    private boolean running;

    public Motor() {
        this.running = false;
    }

    public void start() {
        this.running = true;
    }

    public void stop() {
        this.running = false;
    }

    public boolean isRunning() {
        return running;
    }
}
