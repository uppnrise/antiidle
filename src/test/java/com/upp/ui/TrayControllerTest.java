package com.upp.ui;

import com.upp.i18n.I18nManager;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for the system tray controller in a headless environment.
 */
class TrayControllerTest {

    @Test
    void trayIsNotSupportedWhenHeadless() {
        assertFalse(TrayController.isSupported());
    }

    @Test
    void installFailsGracefullyWithoutTray() {
        Runnable noop = () -> { };
        TrayController controller = new TrayController(I18nManager.getInstance(),
            new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), noop, noop, noop, noop);

        assertFalse(controller.install());
        assertFalse(controller.isInstalled());
        assertDoesNotThrow(() -> controller.notifyInfo("title", "message"));
        assertDoesNotThrow(controller::remove);
    }

    @Test
    void applicationIconIsBundled() {
        assertTrue(AppIcon.load().isPresent());
    }
}
