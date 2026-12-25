package com.elder.health.security;

import com.elder.health.common.utils.Md5Util;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CompatiblePasswordEncoderTest {
    private final CompatiblePasswordEncoder encoder = new CompatiblePasswordEncoder();

    @Test void newPasswordsUseSaltedHashes() {
        String first = encoder.encode("example123");
        String second = encoder.encode("example123");
        assertNotEquals(first, second);
        assertTrue(first.startsWith("$2"));
        assertTrue(encoder.matches("example123", first));
        assertFalse(encoder.matches("wrong", first));
        assertFalse(encoder.upgradeEncoding(first));
    }

    @Test void legacyHashesRemainReadableAndRequireUpgrade() {
        String old = Md5Util.encrypt("example123");
        assertTrue(encoder.matches("example123", old));
        assertFalse(encoder.matches("wrong", old));
        assertTrue(encoder.upgradeEncoding(old));
        assertFalse(encoder.matches("example123", null));
        assertFalse(encoder.matches(null, old));
    }
}
