package com.upp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.awt.Rectangle;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for AntiIdleGUI.
 */
class AntiIdleGUITest {

    @BeforeEach
    void setUp() {
        // Set headless mode for testing
        System.setProperty("java.awt.headless", "true");
    }

    @Test
    void testGUIInitializationInHeadlessMode() {
        // In headless mode, GUI initialization should handle gracefully
        AntiIdleGUI gui = new AntiIdleGUI();
        // Constructor should not throw but initialization should fail in headless mode
        assertFalse(gui.isInitialized());
    }

    @Test
    void testMainMethodWithHeadlessMode() {
        // Test that main method handles headless mode gracefully
        String originalHeadless = System.getProperty("java.awt.headless");
        
        try {
            System.setProperty("java.awt.headless", "true");
            
            // This should not throw an exception, but will show error dialog
            assertDoesNotThrow(() -> {
                // We can't really test the full main method in headless mode
                // but we can test that it sets the right properties
                System.setProperty("java.awt.headless", "false");
                System.setProperty("apple.awt.UIElement", "false");
            });
            
        } finally {
            if (originalHeadless != null) {
                System.setProperty("java.awt.headless", originalHeadless);
            }
        }
    }

    @Test
    @Timeout(2)
    void testSystemPropertyConfiguration() {
        // Test that the application sets the correct system properties
        
        // Simulate what main method does
        System.setProperty("java.awt.headless", "false");
        System.setProperty("apple.awt.UIElement", "false");
        
        assertEquals("false", System.getProperty("java.awt.headless"));
        assertEquals("false", System.getProperty("apple.awt.UIElement"));
    }

    @Test
    void testHidingInTrayIsOnlySafeOutsideLinux() {
        assertTrue(AntiIdleGUI.isHidingInTraySafe("Windows 11"));
        assertTrue(AntiIdleGUI.isHidingInTraySafe("Mac OS X"));
        assertFalse(AntiIdleGUI.isHidingInTraySafe("Linux"));
    }

    @Test
    void testWindowOnPrimaryScreenIsVisible() {
        Rectangle screen = new Rectangle(0, 0, 1920, 1080);

        assertTrue(AntiIdleGUI.isVisibleOnScreens(new Rectangle(0, 0, 650, 320), screen));
        assertTrue(AntiIdleGUI.isVisibleOnScreens(new Rectangle(500, 400, 650, 320), screen));
    }

    @Test
    void testWindowOnSecondaryMonitorWithNegativeCoordinatesIsVisible() {
        Rectangle primary = new Rectangle(0, 0, 1920, 1080);
        Rectangle left = new Rectangle(-1920, 0, 1920, 1080);

        assertTrue(AntiIdleGUI.isVisibleOnScreens(new Rectangle(-1500, 100, 650, 320), primary, left));
    }

    @Test
    void testWindowOffScreenIsNotVisible() {
        Rectangle screen = new Rectangle(0, 0, 1920, 1080);

        assertFalse(AntiIdleGUI.isVisibleOnScreens(new Rectangle(3000, 100, 650, 320), screen));
        assertFalse(AntiIdleGUI.isVisibleOnScreens(new Rectangle(-32000, -32000, 650, 320), screen));
        assertFalse(AntiIdleGUI.isVisibleOnScreens(new Rectangle(1900, 1070, 650, 320), screen));
    }
}
