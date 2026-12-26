package com.upp.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Configuration manager for AntiIdle application.
 * Handles loading and saving of application settings.
 */
public class ConfigurationManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigurationManager.class);
    private static final String CONFIG_FILE_NAME = "antiidle-config.yml";
    private static final String DEFAULT_CONFIG_RESOURCE = "/default-config.yml";
    
    private final ObjectMapper objectMapper;
    private final Path configPath;
    private AntiIdleConfig config;
    
    /**
     * Constructs a new ConfigurationManager and loads the configuration.
     */
    public ConfigurationManager() {
        this.objectMapper = new YAMLMapper();
        this.configPath = getConfigFilePath();
        this.config = loadConfiguration();
    }
    
    /**
     * Gets the configuration file path in the user's home directory.
     */
    private Path getConfigFilePath() {
        String userHome = System.getProperty("user.home");
        return Paths.get(userHome, ".antiidle", CONFIG_FILE_NAME);
    }
    
    /**
     * Loads configuration from file or creates default configuration.
     */
    private AntiIdleConfig loadConfiguration() {
        try {
            if (Files.exists(configPath)) {
                LOGGER.info("Loading configuration from: {}", configPath);
                return objectMapper.readValue(configPath.toFile(), AntiIdleConfig.class);
            } else {
                LOGGER.info("Configuration file not found, creating default configuration");
                return createDefaultConfiguration();
            }
        } catch (JacksonException e) {
            LOGGER.error("Error loading configuration, using defaults", e);
            backUpUnreadableConfiguration();
            return createDefaultConfiguration();
        }
    }
    
    /**
     * Keeps a copy of a configuration file that could not be parsed, so that writing the
     * defaults does not silently destroy the user's settings.
     */
    private void backUpUnreadableConfiguration() {
        Path backup = configPath.resolveSibling(CONFIG_FILE_NAME + ".corrupt");
        try {
            Files.move(configPath, backup, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.warn("Unreadable configuration moved to {}", backup);
        } catch (IOException e) {
            LOGGER.warn("Could not back up unreadable configuration", e);
        }
    }
    
    /**
     * Creates and saves default configuration.
     */
    private AntiIdleConfig createDefaultConfiguration() {
        AntiIdleConfig defaultConfig = new AntiIdleConfig();
        saveConfiguration(defaultConfig);
        return defaultConfig;
    }
    
    /**
     * Saves configuration to file.
     * 
     * @param config the configuration to save
     */
    public void saveConfiguration(AntiIdleConfig config) {
        try {
            // Create directory if it doesn't exist
            Path parentDir = configPath.getParent();
            if (parentDir != null) {
                Files.createDirectories(parentDir);
            }
            
            // Write to a temporary file first so a crash cannot leave a half-written config
            Path temp = configPath.resolveSibling(CONFIG_FILE_NAME + ".tmp");
            objectMapper.writeValue(temp.toFile(), config);
            moveIntoPlace(temp);
            this.config = config;
            LOGGER.info("Configuration saved to: {}", configPath);
        } catch (IOException | JacksonException e) {
            LOGGER.error("Error saving configuration", e);
        }
    }
    
    private void moveIntoPlace(Path temp) throws IOException {
        try {
            Files.move(temp, configPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, configPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }
    
    /**
     * Gets current configuration.
     * 
     * @return a copy of the current configuration
     */
    public AntiIdleConfig getConfig() {
        // Return a defensive copy to prevent external modification
        try {
            String json = objectMapper.writeValueAsString(config);
            return objectMapper.readValue(json, AntiIdleConfig.class);
        } catch (JacksonException e) {
            LOGGER.warn("Failed to create defensive copy, returning original", e);
            return config;
        }
    }
    
    /**
     * Updates configuration with new values.
     * 
     * @param newConfig the new configuration to apply
     */
    public void updateConfig(AntiIdleConfig newConfig) {
        // Create a defensive copy before storing
        try {
            String json = objectMapper.writeValueAsString(newConfig);
            this.config = objectMapper.readValue(json, AntiIdleConfig.class);
            saveConfiguration(this.config);
        } catch (JacksonException e) {
            LOGGER.error("Failed to update configuration", e);
            throw new RuntimeException("Configuration update failed", e);
        }
    }
    
    /**
     * Reloads configuration from file.
     */
    public void reloadConfiguration() {
        this.config = loadConfiguration();
    }
    
    /**
     * Configuration data class.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AntiIdleConfig {
        @JsonProperty("activity")
        private ActivitySettings activity = new ActivitySettings();
        
        @JsonProperty("gui")
        private GuiSettings gui = new GuiSettings();
        
        @JsonProperty("system")
        private SystemSettings system = new SystemSettings();
        
        /**
         * Constructs a new AntiIdleConfig with default settings.
         */
        public AntiIdleConfig() {
            // Default constructor with default field initialization
        }
        
        /**
         * Gets the activity settings.
         * 
         * @return the activity settings
         */
        public ActivitySettings getActivity() {
            return activity;
        }
        
        /**
         * Sets the activity settings.
         * 
         * @param activity the activity settings to set
         */
        public void setActivity(ActivitySettings activity) {
            this.activity = activity;
        }
        
        /**
         * Gets the GUI settings.
         * 
         * @return the GUI settings
         */
        public GuiSettings getGui() {
            return gui;
        }
        
        /**
         * Sets the GUI settings.
         * 
         * @param gui the GUI settings to set
         */
        public void setGui(GuiSettings gui) {
            this.gui = gui;
        }
        
        /**
         * Gets the system settings.
         * 
         * @return the system settings
         */
        public SystemSettings getSystem() {
            return system;
        }
        
        /**
         * Sets the system settings.
         * 
         * @param system the system settings to set
         */
        public void setSystem(SystemSettings system) {
            this.system = system;
        }
    }
    
    /**
     * Activity simulation settings.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ActivitySettings {
        /** Smallest allowed interval between activity simulations, in seconds. */
        public static final int MIN_INTERVAL_SECONDS = 5;
        /** Largest allowed interval between activity simulations, in seconds. */
        public static final int MAX_INTERVAL_SECONDS = 300;
        /** Smallest allowed mouse movement distance, in pixels. */
        public static final int MIN_MOUSE_DISTANCE = 1;
        /** Largest allowed mouse movement distance, in pixels. */
        public static final int MAX_MOUSE_DISTANCE = 50;
        /** Smallest allowed key press duration, in milliseconds. */
        public static final int MIN_KEY_DURATION_MS = 10;
        /** Largest allowed key press duration, in milliseconds. */
        public static final int MAX_KEY_DURATION_MS = 1000;

        @JsonProperty("interval_seconds")
        private int intervalSeconds = 30;
        
        @JsonProperty("mouse_movement_enabled")
        private boolean mouseMovementEnabled = true;
        
        @JsonProperty("mouse_movement_distance")
        private int mouseMovementDistance = 1;
        
        @JsonProperty("keyboard_simulation_enabled")
        private boolean keyboardSimulationEnabled = true;
        
        @JsonProperty("simulation_key")
        private String simulationKey = "SHIFT";
        
        @JsonProperty("key_press_duration_ms")
        private int keyPressDurationMs = 100;
        
        /**
         * Constructs a new ActivitySettings with default values.
         */
        public ActivitySettings() {
            // Default constructor with default field initialization
        }
        
        /**
         * Gets the interval between simulations in seconds.
         * 
         * @return the interval in seconds
         */
        public int getIntervalSeconds() {
            return intervalSeconds;
        }
        
        /**
         * Sets the interval between simulations in seconds.
         * 
         * @param intervalSeconds the interval in seconds
         */
        public void setIntervalSeconds(int intervalSeconds) {
            this.intervalSeconds = clamp(intervalSeconds, MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS);
        }
        
        /**
         * Checks if mouse movement is enabled.
         * 
         * @return true if enabled, false otherwise
         */
        public boolean isMouseMovementEnabled() {
            return mouseMovementEnabled;
        }
        
        /**
         * Sets whether mouse movement is enabled.
         * 
         * @param mouseMovementEnabled true to enable, false to disable
         */
        public void setMouseMovementEnabled(boolean mouseMovementEnabled) {
            this.mouseMovementEnabled = mouseMovementEnabled;
        }
        
        /**
         * Gets the mouse movement distance in pixels.
         * 
         * @return the distance in pixels
         */
        public int getMouseMovementDistance() {
            return mouseMovementDistance;
        }
        
        /**
         * Sets the mouse movement distance in pixels.
         * 
         * @param mouseMovementDistance the distance in pixels
         */
        public void setMouseMovementDistance(int mouseMovementDistance) {
            this.mouseMovementDistance = clamp(mouseMovementDistance, MIN_MOUSE_DISTANCE, MAX_MOUSE_DISTANCE);
        }
        
        /**
         * Checks if keyboard simulation is enabled.
         * 
         * @return true if enabled, false otherwise
         */
        public boolean isKeyboardSimulationEnabled() {
            return keyboardSimulationEnabled;
        }
        
        /**
         * Sets whether keyboard simulation is enabled.
         * 
         * @param keyboardSimulationEnabled true to enable, false to disable
         */
        public void setKeyboardSimulationEnabled(boolean keyboardSimulationEnabled) {
            this.keyboardSimulationEnabled = keyboardSimulationEnabled;
        }
        
        /**
         * Gets the simulation key name.
         * 
         * @return the key name
         */
        public String getSimulationKey() {
            return simulationKey;
        }
        
        /**
         * Sets the simulation key name.
         * 
         * @param simulationKey the key name
         */
        public void setSimulationKey(String simulationKey) {
            this.simulationKey = simulationKey;
        }
        
        /**
         * Gets the key press duration in milliseconds.
         * 
         * @return the duration in milliseconds
         */
        public int getKeyPressDurationMs() {
            return keyPressDurationMs;
        }
        
        /**
         * Sets the key press duration in milliseconds.
         * 
         * @param keyPressDurationMs the duration in milliseconds
         */
        public void setKeyPressDurationMs(int keyPressDurationMs) {
            this.keyPressDurationMs = clamp(keyPressDurationMs, MIN_KEY_DURATION_MS, MAX_KEY_DURATION_MS);
        }
        
        private static int clamp(int value, int min, int max) {
            return Math.max(min, Math.min(max, value));
        }
    }
    
    /**
     * GUI settings.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GuiSettings {
        /** Marker value meaning "no saved window position, center on screen". */
        public static final int POSITION_UNSET = -1;

        @JsonProperty("start_minimized")
        private boolean startMinimized = false;
        
        @JsonProperty("minimize_to_tray")
        private boolean minimizeToTray = true;
        
        @JsonProperty("show_notifications")
        private boolean showNotifications = true;
        
        @JsonProperty("dark_mode")
        private boolean darkMode = false;
        
        @JsonProperty("window_position_x")
        private int windowPositionX = POSITION_UNSET;
        
        @JsonProperty("window_position_y")
        private int windowPositionY = POSITION_UNSET;
        
        @JsonProperty("language")
        private String language = "en";
        
        @JsonProperty("theme")
        private String theme = "system";
        
        /**
         * Constructs a new GuiSettings with default values.
         */
        public GuiSettings() {
            // Default constructor with default field initialization
        }
        
        /**
         * Checks if the application should start minimized.
         * 
         * @return true if should start minimized, false otherwise
         */
        public boolean isStartMinimized() {
            return startMinimized;
        }
        
        /**
         * Sets whether the application should start minimized.
         * 
         * @param startMinimized true to start minimized, false otherwise
         */
        public void setStartMinimized(boolean startMinimized) {
            this.startMinimized = startMinimized;
        }
        
        /**
         * Checks if the application should minimize to tray.
         * 
         * @return true if should minimize to tray, false otherwise
         */
        public boolean isMinimizeToTray() {
            return minimizeToTray;
        }
        
        /**
         * Sets whether the application should minimize to tray.
         * 
         * @param minimizeToTray true to minimize to tray, false otherwise
         */
        public void setMinimizeToTray(boolean minimizeToTray) {
            this.minimizeToTray = minimizeToTray;
        }
        
        /**
         * Checks if notifications should be shown.
         * 
         * @return true if notifications should be shown, false otherwise
         */
        public boolean isShowNotifications() {
            return showNotifications;
        }
        
        /**
         * Sets whether notifications should be shown.
         * 
         * @param showNotifications true to show notifications, false otherwise
         */
        public void setShowNotifications(boolean showNotifications) {
            this.showNotifications = showNotifications;
        }
        
        /**
         * Checks if dark mode is enabled.
         * 
         * @return true if dark mode is enabled, false otherwise
         */
        public boolean isDarkMode() {
            return darkMode;
        }
        
        /**
         * Sets whether dark mode is enabled.
         * 
         * @param darkMode true to enable dark mode, false otherwise
         */
        public void setDarkMode(boolean darkMode) {
            this.darkMode = darkMode;
        }
        
        /**
         * Gets the window X position.
         * 
         * @return the X position
         */
        public int getWindowPositionX() {
            return windowPositionX;
        }
        
        /**
         * Sets the window X position.
         * 
         * @param windowPositionX the X position
         */
        public void setWindowPositionX(int windowPositionX) {
            this.windowPositionX = windowPositionX;
        }
        
        /**
         * Gets the window Y position.
         * 
         * @return the Y position
         */
        public int getWindowPositionY() {
            return windowPositionY;
        }
        
        /**
         * Sets the window Y position.
         * 
         * @param windowPositionY the Y position
         */
        public void setWindowPositionY(int windowPositionY) {
            this.windowPositionY = windowPositionY;
        }
        
        /**
         * Gets the application language.
         * 
         * @return the language code
         */
        public String getLanguage() {
            return language;
        }
        
        /**
         * Sets the application language.
         * 
         * @param language the language code
         */
        public void setLanguage(String language) {
            this.language = language;
        }
        
        /**
         * Gets the application theme.
         * 
         * @return the theme name
         */
        public String getTheme() {
            return theme;
        }
        
        /**
         * Sets the application theme.
         * 
         * @param theme the theme name
         */
        public void setTheme(String theme) {
            this.theme = theme;
        }
    }
    
    /**
     * System settings.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SystemSettings {
        @JsonProperty("auto_start")
        private boolean autoStart = false;
        
        /**
         * Constructs a new SystemSettings with default values.
         */
        public SystemSettings() {
            // Default constructor with default field initialization
        }
        
        /**
         * Checks if auto-start is enabled.
         * 
         * @return true if auto-start is enabled, false otherwise
         */
        public boolean isAutoStart() {
            return autoStart;
        }
        
        /**
         * Sets whether auto-start is enabled.
         * 
         * @param autoStart true to enable auto-start, false otherwise
         */
        public void setAutoStart(boolean autoStart) {
            this.autoStart = autoStart;
        }
    }
}
