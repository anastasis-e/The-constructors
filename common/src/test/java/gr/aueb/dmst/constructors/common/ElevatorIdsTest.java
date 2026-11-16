package gr.aueb.dmst.constructors.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ElevatorIdsTest {

    @Test
    void acceptsCapitalLetters() {
        assertEquals("A", ElevatorIds.requireValid("A"));
        assertEquals("Z", ElevatorIds.requireValid("Z"));
    }

    @Test
    void rejectsEverythingElse() {
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid("a"));
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid("AB"));
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid(""));
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid("Α")); // Greek alpha
        assertThrows(IllegalArgumentException.class, () -> ElevatorIds.requireValid(null));
    }
}