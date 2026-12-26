package com.upp.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the parsing of operating system theme queries.
 */
class SystemThemeTest {

    @Test
    void macOsDarkModeIsDetected() {
        assertTrue(SystemTheme.parseMacOs("Dark\n"));
        assertFalse(SystemTheme.parseMacOs(""));
        assertFalse(SystemTheme.parseMacOs("Light"));
    }

    @Test
    void windowsDarkModeIsDetected() {
        String dark = "\r\nHKEY_CURRENT_USER\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize\r\n"
            + "    AppsUseLightTheme    REG_DWORD    0x0\r\n";
        String light = dark.replace("0x0", "0x1");

        assertTrue(SystemTheme.parseWindows(dark));
        assertFalse(SystemTheme.parseWindows(light));
        assertFalse(SystemTheme.parseWindows(""));
    }

    @Test
    void gnomeDarkModeIsDetected() {
        assertTrue(SystemTheme.parseGnome("'prefer-dark'\n"));
        assertFalse(SystemTheme.parseGnome("'default'\n"));
        assertFalse(SystemTheme.parseGnome(""));
    }

    @Test
    void detectionNeverThrows() {
        assertDoesNotThrow(SystemTheme::isSystemDark);
    }
}
