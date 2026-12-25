package com.upp.i18n;

import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Guards that all translations define the same keys.
 */
class MessageBundleConsistencyTest {
    private static final String BASE_NAME = "i18n.messages";

    @Test
    void germanAndEnglishDefineTheSameKeys() {
        Set<String> english = new TreeSet<>(ResourceBundle.getBundle(BASE_NAME, Locale.ENGLISH).keySet());
        Set<String> german = new TreeSet<>(ResourceBundle.getBundle(BASE_NAME, Locale.GERMAN).keySet());

        assertFalse(english.isEmpty());
        assertEquals(english, german);
    }
}
