package gr.aueb.dmst.constructors.elevator.hardware;

/** The interface to the elevator's door mechanism. */
public interface Door {

    /**
     * Opens the doors and returns when they are fully open.
     *
     * @throws InterruptedException if the thread is interrupted meanwhile
     */
    void open() throws InterruptedException;

    /**
     * Closes the doors and returns when they are fully closed.
     *
     * @throws InterruptedException if the thread is interrupted meanwhile
     */
    void close() throws InterruptedException;
}