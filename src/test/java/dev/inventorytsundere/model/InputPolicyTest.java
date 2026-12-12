package dev.inventorytsundere.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InputPolicyTest {
    @Test void vanillaItemActionsWinExceptForIntentionalAltGrabWithAnEmptyCursor() {
        for (int locks : new int[]{0, 16, 32, 48}) {
            assertTrue(InputPolicy.canCapture(false, false, locks, 0), "Empty slot");
            assertFalse(InputPolicy.canCapture(true, false, locks, 0), "Occupied slot");
            assertTrue(InputPolicy.canCapture(true, false, locks | 4, 0), "Alt over item");
            assertTrue(InputPolicy.canCapture(false, false, locks | 4, 0), "Alt over empty slot");
            for (int keys = 0; keys < 16; keys++) {
                int modifiers = keys | locks;
                for (boolean occupied : new boolean[]{true, false}) {
                    assertFalse(InputPolicy.canCapture(occupied, true, modifiers, 0), "Held stack");
                    assertFalse(InputPolicy.canCapture(occupied, false, modifiers, 1), "Right click");
                    assertFalse(InputPolicy.canCapture(occupied, false, modifiers, 2), "Middle click");
                    if ((keys & (1 | 2 | 8)) != 0) {
                        assertFalse(InputPolicy.canCapture(occupied, false, modifiers, 0),
                                "Never consume Shift, Ctrl or Super combinations: " + keys);
                    }
                }
            }
        }
    }
}
