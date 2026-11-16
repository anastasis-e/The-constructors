package gr.aueb.dmst.constructors.common;

/** Checks elevator ids: every elevator is named by one capital letter A-Z. */
public final class ElevatorIds {

    private ElevatorIds() {
    }

    /**
     * Returns the id if it is one capital letter A-Z.
     *
     * @param id the elevator id
     * @return the same id
     * @throws IllegalArgumentException if the id is null or not one capital letter
     */
    public static String requireValid(String id) {
        if (id == null || !id.matches("[A-Z]")) {
            throw new IllegalArgumentException("Elevator id must be one capital letter A-Z: " + id);
        }
        return id;
    }
}