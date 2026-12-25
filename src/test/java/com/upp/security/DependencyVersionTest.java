package com.upp.security;

import ch.qos.logback.classic.Logger;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the minimum dependency versions required to address known vulnerabilities.
 * Newer versions (for example from automated dependency updates) are accepted.
 */
class DependencyVersionTest {

    @Test
    void usesPatchedJacksonDatabindVersion() {
        assertAtLeast("3.3.1", ObjectMapper.class.getPackage().getImplementationVersion());
    }

    @Test
    void usesPatchedLogbackVersion() {
        assertAtLeast("1.6.5", Logger.class.getPackage().getImplementationVersion());
    }

    @Test
    void versionComparisonHandlesMultiDigitSegments() {
        assertTrue(compareVersions("1.6.10", "1.6.5") > 0);
        assertTrue(compareVersions("3.3.1", "3.3.1") == 0);
        assertTrue(compareVersions("3.2.9", "3.3.1") < 0);
    }

    private static void assertAtLeast(String minimum, String actual) {
        assertNotNull(actual, "dependency version not found in jar manifest");
        assertTrue(compareVersions(actual, minimum) >= 0,
            "expected at least " + minimum + " but was " + actual);
    }

    private static int compareVersions(String a, String b) {
        String[] left = a.split("[^0-9]+");
        String[] right = b.split("[^0-9]+");
        for (int i = 0; i < Math.max(left.length, right.length); i++) {
            int l = i < left.length && !left[i].isEmpty() ? Integer.parseInt(left[i]) : 0;
            int r = i < right.length && !right[i].isEmpty() ? Integer.parseInt(right[i]) : 0;
            if (l != r) {
                return Integer.compare(l, r);
            }
        }
        return 0;
    }
}
