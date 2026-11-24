package gr.aueb.dmst.constructors.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ElevatorIdsTest {

    @Test
    void acceptsLettersFromAT() {
        assertEquals("A", ElevatorIds.requireValid("A"));
        assertEquals("T", ElevatorIds.requireValid("T"));
    }

    @Test
    void rejectsLettersOutsideATAndInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid("U"));
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid("Z"));
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid("a"));
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid("AB"));
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid(""));
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid("Α"));
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid(null));
    }
}
