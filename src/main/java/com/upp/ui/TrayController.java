package com.upp.ui;

import com.upp.i18n.I18nManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.AWTException;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;

/**
 * Manages the system tray icon: a popup menu to show the window, start/stop
 * idle prevention and exit, plus optional notification messages.
 */
public final class TrayController {
    private static final Logger LOGGER = LoggerFactory.getLogger(TrayController.class);

    private final I18nManager i18n;
    private final Image image;
    private final Runnable onShow;
    private final Runnable onStart;
    private final Runnable onStop;
    private final Runnable onExit;
    private TrayIcon trayIcon;

    /**
     * Creates a tray controller. The icon is not shown until {@link #install()} is called.
     *
     * @param i18n localized message source for the menu labels
     * @param image the tray icon image
     * @param onShow action that restores the main window
     * @param onStart action that starts idle prevention
     * @param onStop action that stops idle prevention
     * @param onExit action that exits the application
     */
    @edu.umd.cs.findbugs.annotations.SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "Collaborators are shared on purpose; the image is read-only and i18n is a singleton"
    )
    public TrayController(I18nManager i18n, Image image, Runnable onShow,
                          Runnable onStart, Runnable onStop, Runnable onExit) {
        this.i18n = i18n;
        this.image = image;
        this.onShow = onShow;
        this.onStart = onStart;
        this.onStop = onStop;
        this.onExit = onExit;
    }

    /**
     * Checks whether the current platform and environment provide a system tray.
     *
     * @return true if a system tray is available
     */
    public static boolean isSupported() {
        return !GraphicsEnvironment.isHeadless() && SystemTray.isSupported();
    }

    /**
     * Adds the icon to the system tray.
     *
     * @return true if the icon is now installed, false if the tray is unavailable or adding failed
     */
    public boolean install() {
        if (trayIcon != null) {
            return true;
        }
        if (!isSupported()) {
            return false;
        }

        PopupMenu menu = new PopupMenu();
        menu.add(menuItem(i18n.getMessage("tray.show"), onShow));
        menu.addSeparator();
        menu.add(menuItem(i18n.getMessage("tray.start"), onStart));
        menu.add(menuItem(i18n.getMessage("tray.stop"), onStop));
        menu.addSeparator();
        menu.add(menuItem(i18n.getMessage("tray.exit"), onExit));

        TrayIcon icon = new TrayIcon(image, i18n.getMessage("tray.tooltip"), menu);
        icon.setImageAutoSize(true);
        icon.addActionListener(e -> onShow.run());

        try {
            SystemTray.getSystemTray().add(icon);
            trayIcon = icon;
            LOGGER.info("System tray icon installed");
            return true;
        } catch (AWTException | RuntimeException e) {
            LOGGER.warn("Could not add system tray icon", e);
            return false;
        }
    }

    /**
     * Checks whether the tray icon is currently installed.
     *
     * @return true if installed
     */
    public boolean isInstalled() {
        return trayIcon != null;
    }

    /**
     * Shows an informational notification next to the tray icon, if installed.
     *
     * @param title the notification title
     * @param message the notification text
     */
    public void notifyInfo(String title, String message) {
        if (trayIcon != null) {
            trayIcon.displayMessage(title, message, TrayIcon.MessageType.INFO);
        }
    }

    /**
     * Removes the icon from the system tray.
     */
    public void remove() {
        if (trayIcon != null) {
            SystemTray.getSystemTray().remove(trayIcon);
            trayIcon = null;
            LOGGER.info("System tray icon removed");
        }
    }

    private static MenuItem menuItem(String label, Runnable action) {
        MenuItem item = new MenuItem(label);
        item.addActionListener(e -> action.run());
        return item;
    }
}
