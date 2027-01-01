package com.fullaicontr;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AccessibilityHelperTest {
    @Test
    public void computesWcagContrastRatioAndEnforcesAaThresholds() {
        assertEquals(21.0, AccessibilityHelper.contrastRatio(0xFF000000, 0xFFFFFFFF), 0.01);
        assertTrue(AccessibilityHelper.meetsWcagAa(0xFF111111, 0xFFFFFFFF, false));
        assertTrue(AccessibilityHelper.meetsWcagAa(0xFFF5F5F5, 0xFF1E1E1E, false));
        assertFalse(AccessibilityHelper.meetsWcagAa(0xFFAAAAAA, 0xFFFFFFFF, false));
        assertTrue(AccessibilityHelper.meetsWcagAa(0xFF949494, 0xFFFFFFFF, true));
    }
}
