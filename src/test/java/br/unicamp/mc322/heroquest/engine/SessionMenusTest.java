package br.unicamp.mc322.heroquest.engine;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SessionMenusTest {

    @Test
    void slotLabelsAndParserSupportBothSingleKeyHexAndNumericSlotsUpTo12() {
        assertEquals("1", SessionMenus.slotLabel(1));
        assertEquals("9", SessionMenus.slotLabel(9));
        assertEquals("A", SessionMenus.slotLabel(10));
        assertEquals("B", SessionMenus.slotLabel(11));
        assertEquals("C", SessionMenus.slotLabel(12));

        // Single-key TTY inputs
        assertEquals(1, SessionMenus.parseSlotKey("1", 12));
        assertEquals(10, SessionMenus.parseSlotKey("a", 12));
        assertEquals(11, SessionMenus.parseSlotKey("B", 12));
        assertEquals(12, SessionMenus.parseSlotKey("C", 12));

        // Line-mode numeric inputs
        assertEquals(10, SessionMenus.parseSlotKey("10", 12));
        assertEquals(12, SessionMenus.parseSlotKey("12", 12));

        // Cancel & out-of-range inputs
        assertEquals(0, SessionMenus.parseSlotKey("0", 12));
        assertEquals(0, SessionMenus.parseSlotKey("CANCEL", 12));
        assertEquals(0, SessionMenus.parseSlotKey("C", 10));
        assertEquals(0, SessionMenus.parseSlotKey("13", 12));
    }
}
