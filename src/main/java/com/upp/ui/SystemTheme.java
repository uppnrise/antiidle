package com.upp.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detects whether the operating system is currently using a dark theme.
 */
public final class SystemTheme {
    private static final Logger LOGGER = LoggerFactory.getLogger(SystemTheme.class);
    private static final long TIMEOUT_SECONDS = 2;
    private static final Pattern WINDOWS_LIGHT_THEME =
        Pattern.compile("AppsUseLightTheme\\s+REG_DWORD\\s+0x([0-9a-fA-F]+)");

    private SystemTheme() {
        // Utility class
    }

    /**
     * Checks whether the operating system uses a dark theme.
     *
     * @return true if a dark system theme was detected, false for light or when it cannot be determined
     */
    public static boolean isSystemDark() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (os.contains("mac")) {
                return parseMacOs(run("defaults", "read", "-g", "AppleInterfaceStyle"));
            }
            if (os.contains("win")) {
                return parseWindows(run("reg", "query",
                    "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                    "/v", "AppsUseLightTheme"));
            }
            return parseGnome(run("gsettings", "get", "org.gnome.desktop.interface", "color-scheme"));
        } catch (IOException e) {
            LOGGER.debug("Could not detect the system theme", e);
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Parses the output of {@code defaults read -g AppleInterfaceStyle}.
     *
     * @param output the command output (empty when the style key does not exist, i.e. light mode)
     * @return true if macOS is in dark mode
     */
    static boolean parseMacOs(String output) {
        return "dark".equalsIgnoreCase(output.trim());
    }

    /**
     * Parses the output of {@code reg query ... /v AppsUseLightTheme}.
     *
     * @param output the command output
     * @return true if Windows apps use the dark theme
     */
    static boolean parseWindows(String output) {
        Matcher matcher = WINDOWS_LIGHT_THEME.matcher(output);
        return matcher.find() && Long.parseLong(matcher.group(1), 16) == 0;
    }

    /**
     * Parses the output of {@code gsettings get org.gnome.desktop.interface color-scheme}.
     *
     * @param output the command output, for example {@code 'prefer-dark'}
     * @return true if the dark color scheme is preferred
     */
    static boolean parseGnome(String output) {
        return output.toLowerCase(Locale.ROOT).contains("dark");
    }

    private static String run(String... command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(List.of(command)).redirectErrorStream(true).start();
        try {
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                return "";
            }
            if (process.exitValue() != 0) {
                return "";
            }
            return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } finally {
            process.destroy();
        }
    }
}
