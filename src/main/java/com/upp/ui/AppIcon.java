package com.upp.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

/**
 * Loads the application icon bundled with the jar.
 */
public final class AppIcon {
    private static final Logger LOGGER = LoggerFactory.getLogger(AppIcon.class);
    private static final String RESOURCE = "/icons/antiidle.png";

    private AppIcon() {
        // Utility class
    }

    /**
     * Loads the application icon.
     *
     * @return the icon image, or empty if it could not be loaded
     */
    public static Optional<Image> load() {
        try (InputStream in = AppIcon.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                LOGGER.warn("Application icon resource not found: {}", RESOURCE);
                return Optional.empty();
            }
            return Optional.ofNullable(ImageIO.read(in));
        } catch (IOException e) {
            LOGGER.warn("Could not load application icon", e);
            return Optional.empty();
        }
    }
}
