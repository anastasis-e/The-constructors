/**
 * Simple starter class, used as a test
 * It will be replaced by the real elevator controller code.
 */

public class Elevator {
    private int currentFloor =0;

    public void moveTo(int floor) {
        currentFloor = floor;
        System.out.println("Ο ανελκυστήρας πήγε στον όροφο " + currentFloor);
    }

    public static void main(String[] args) {
        Elevator elevator = new Elevator();
        elevator.moveTo(3);
        System.out.println("Hey");
    }
}
