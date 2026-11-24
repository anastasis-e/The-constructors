package gr.aueb.dmst.constructors.common;

/** Checks elevator ids: every elevator is named by one capital letter A-T. */
public final class ElevatorIds {

    private ElevatorIds() {
    }

    /**
     * Returns the id if it is one capital letter from A to T.
     *
     * @param id the elevator id
     * @return the same id
     * @throws IllegalArgumentException if the id is invalid
     */
    public static String requireValid(String id) {
        if (id == null || !id.matches("[A-T]")) {
            throw new IllegalArgumentException(
                    "Elevator id must be one capital letter A-T: " + id);
        }
        return id;
    }
}
