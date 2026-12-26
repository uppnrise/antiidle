package com.upp.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for ConfigurationManager.
 */
class ConfigurationManagerTest {

    @TempDir
    private Path tempDir;
    
    private ConfigurationManager configManager;

    @BeforeEach
    void setUp() {
        // Override the config path to use temp directory for testing
        System.setProperty("user.home", tempDir.toString());
        configManager = new ConfigurationManager();
    }

    @Test
    void testDefaultConfiguration() {
        ConfigurationManager.AntiIdleConfig config = configManager.getConfig();
        
        assertNotNull(config);
        assertNotNull(config.getActivity());
        assertNotNull(config.getGui());
        assertNotNull(config.getSystem());
        
        // Test default values
        assertEquals(30, config.getActivity().getIntervalSeconds());
        assertTrue(config.getActivity().isMouseMovementEnabled());
        assertTrue(config.getActivity().isKeyboardSimulationEnabled());
        assertEquals("SHIFT", config.getActivity().getSimulationKey());
        assertEquals(100, config.getActivity().getKeyPressDurationMs());
    }

    @Test
    void testConfigurationPersistence() throws IOException {
        // Modify configuration
        ConfigurationManager.AntiIdleConfig config = configManager.getConfig();
        config.getActivity().setIntervalSeconds(60);
        config.getActivity().setSimulationKey("CTRL");
        config.getGui().setStartMinimized(true);
        
        // Save configuration
        configManager.updateConfig(config);
        
        // Create new configuration manager to test loading
        ConfigurationManager newConfigManager = new ConfigurationManager();
        ConfigurationManager.AntiIdleConfig loadedConfig = newConfigManager.getConfig();
        
        // Verify loaded configuration
        assertEquals(60, loadedConfig.getActivity().getIntervalSeconds());
        assertEquals("CTRL", loadedConfig.getActivity().getSimulationKey());
        assertTrue(loadedConfig.getGui().isStartMinimized());
    }

    @Test
    void testConfigurationFileCreation() {
        Path configFile = tempDir.resolve(".antiidle").resolve("antiidle-config.yml");
        assertTrue(Files.exists(configFile));
    }

    @Test
    void testReloadConfiguration() {
        // Modify and save configuration
        ConfigurationManager.AntiIdleConfig config = configManager.getConfig();
        config.getActivity().setIntervalSeconds(45);
        configManager.updateConfig(config);
        
        // Modify in-memory config without saving
        config.getActivity().setIntervalSeconds(90);
        
        // Reload should restore saved value
        configManager.reloadConfiguration();
        assertEquals(45, configManager.getConfig().getActivity().getIntervalSeconds());
    }

    @Test
    void testLegacyConfigurationWithRemovedSettingsStillLoads() throws IOException {
        Path configFile = tempDir.resolve(".antiidle").resolve("antiidle-config.yml");
        Files.writeString(configFile, """
            activity:
              interval_seconds: 120
              some_future_option: 1
            gui:
              language: "de"
            system:
              auto_start: true
              start_on_boot: true
              check_for_updates: true
            logging:
              log_level: "DEBUG"
              keep_log_files: 5
            """);

        ConfigurationManager.AntiIdleConfig loaded = new ConfigurationManager().getConfig();

        assertEquals(120, loaded.getActivity().getIntervalSeconds());
        assertEquals("de", loaded.getGui().getLanguage());
        assertTrue(loaded.getSystem().isAutoStart());
    }

    @Test
    void testOutOfRangeValuesAreClamped() {
        ConfigurationManager.ActivitySettings activity = new ConfigurationManager.ActivitySettings();

        activity.setIntervalSeconds(0);
        assertEquals(ConfigurationManager.ActivitySettings.MIN_INTERVAL_SECONDS, activity.getIntervalSeconds());
        activity.setIntervalSeconds(-30);
        assertEquals(ConfigurationManager.ActivitySettings.MIN_INTERVAL_SECONDS, activity.getIntervalSeconds());
        activity.setIntervalSeconds(100_000);
        assertEquals(ConfigurationManager.ActivitySettings.MAX_INTERVAL_SECONDS, activity.getIntervalSeconds());

        activity.setMouseMovementDistance(5_000);
        assertEquals(ConfigurationManager.ActivitySettings.MAX_MOUSE_DISTANCE, activity.getMouseMovementDistance());

        activity.setKeyPressDurationMs(0);
        assertEquals(ConfigurationManager.ActivitySettings.MIN_KEY_DURATION_MS, activity.getKeyPressDurationMs());
    }

    @Test
    void testOutOfRangeValueInFileIsClampedOnLoad() throws IOException {
        Path configFile = tempDir.resolve(".antiidle").resolve("antiidle-config.yml");
        Files.writeString(configFile, "activity:\n  interval_seconds: 0\n");

        ConfigurationManager.AntiIdleConfig loaded = new ConfigurationManager().getConfig();

        assertEquals(ConfigurationManager.ActivitySettings.MIN_INTERVAL_SECONDS,
            loaded.getActivity().getIntervalSeconds());
    }

    @Test
    void testWindowPositionIsUnsetByDefault() {
        ConfigurationManager.GuiSettings gui = configManager.getConfig().getGui();

        assertEquals(ConfigurationManager.GuiSettings.POSITION_UNSET, gui.getWindowPositionX());
        assertEquals(ConfigurationManager.GuiSettings.POSITION_UNSET, gui.getWindowPositionY());
    }

    @Test
    void testAllGuiAndSystemSettingsRoundTrip() {
        ConfigurationManager.AntiIdleConfig config = configManager.getConfig();
        ConfigurationManager.GuiSettings gui = config.getGui();
        gui.setStartMinimized(true);
        gui.setMinimizeToTray(false);
        gui.setShowNotifications(false);
        gui.setDarkMode(true);
        gui.setWindowPositionX(-1200);
        gui.setWindowPositionY(80);
        gui.setLanguage("de");
        gui.setTheme("dark");
        config.getSystem().setAutoStart(true);
        config.getActivity().setMouseMovementEnabled(false);
        config.getActivity().setKeyboardSimulationEnabled(false);
        config.getActivity().setMouseMovementDistance(7);
        config.getActivity().setKeyPressDurationMs(250);
        configManager.updateConfig(config);

        ConfigurationManager.AntiIdleConfig loaded = new ConfigurationManager().getConfig();

        assertTrue(loaded.getGui().isStartMinimized());
        assertFalse(loaded.getGui().isMinimizeToTray());
        assertFalse(loaded.getGui().isShowNotifications());
        assertTrue(loaded.getGui().isDarkMode());
        assertEquals(-1200, loaded.getGui().getWindowPositionX());
        assertEquals(80, loaded.getGui().getWindowPositionY());
        assertEquals("de", loaded.getGui().getLanguage());
        assertEquals("dark", loaded.getGui().getTheme());
        assertTrue(loaded.getSystem().isAutoStart());
        assertFalse(loaded.getActivity().isMouseMovementEnabled());
        assertFalse(loaded.getActivity().isKeyboardSimulationEnabled());
        assertEquals(7, loaded.getActivity().getMouseMovementDistance());
        assertEquals(250, loaded.getActivity().getKeyPressDurationMs());
    }

    @Test
    void testUnreadableConfigurationIsBackedUpBeforeDefaultsAreWritten() throws IOException {
        Path dir = tempDir.resolve(".antiidle");
        Path configFile = dir.resolve("antiidle-config.yml");
        String broken = "activity: [this is: not valid\n  yaml: {";
        Files.writeString(configFile, broken);

        ConfigurationManager.AntiIdleConfig loaded = new ConfigurationManager().getConfig();

        assertEquals(30, loaded.getActivity().getIntervalSeconds());
        assertEquals(broken, Files.readString(dir.resolve("antiidle-config.yml.corrupt")));
        assertTrue(Files.exists(configFile));
    }

    @Test
    void testSaveLeavesNoTemporaryFileBehind() {
        ConfigurationManager.AntiIdleConfig config = configManager.getConfig();
        config.getActivity().setIntervalSeconds(90);
        configManager.updateConfig(config);

        Path dir = tempDir.resolve(".antiidle");
        assertFalse(Files.exists(dir.resolve("antiidle-config.yml.tmp")));
        assertEquals(90, new ConfigurationManager().getConfig().getActivity().getIntervalSeconds());
    }
}
