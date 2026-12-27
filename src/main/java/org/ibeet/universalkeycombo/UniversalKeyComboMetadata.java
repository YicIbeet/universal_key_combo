package org.ibeet.universalkeycombo;

/**
 * Single source of truth for the version string.
 *
 * <p>Must match {@code gradle.properties} {@code mod_version} and
 * {@code release.json}.</p>
 */
public final class UniversalKeyComboMetadata {

    public static final String MOD_VERSION = "0.1.0";

    private UniversalKeyComboMetadata() {
    }
}
