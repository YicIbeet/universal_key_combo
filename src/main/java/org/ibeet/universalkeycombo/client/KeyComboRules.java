package org.ibeet.universalkeycombo.client;

/**
 * Pure rules shared by the runtime code, the key binding screen and the
 * offline self-test. This class deliberately has no Minecraft imports.
 */
public final class KeyComboRules {

    /** GLFW's "unknown" key value. */
    public static final int UNKNOWN_CODE = -1;

    /** Mouse buttons are 0..7; keyboard key codes start at space (32). */
    public static final int MIN_KEYBOARD_CODE = 32;

    private static final int[] STANDARD_MODIFIER_CODES = {340, 341, 342, 344, 345, 346};
    private static final String[] STANDARD_MODIFIER_TOKENS = {"CONTROL", "SHIFT", "ALT", "NONE"};

    private KeyComboRules() {
    }

    public static boolean isStandardModifierCode(int keyCode) {
        for (int standardCode : STANDARD_MODIFIER_CODES) {
            if (keyCode == standardCode) {
                return true;
            }
        }
        return false;
    }

    public static boolean isUsableCustomModifierCode(int keyCode) {
        return keyCode >= MIN_KEYBOARD_CODE && !isStandardModifierCode(keyCode);
    }

    public static boolean isStandardModifierToken(String token) {
        for (String standardToken : STANDARD_MODIFIER_TOKENS) {
            if (standardToken.equals(token)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Applies Forge's "one active modifier" selection idea to arbitrary keys.
     * Standard modifiers are handled before this function is called; here the
     * most recently pressed modifier that is still down and registered as a
     * custom modifier wins. The main key itself never becomes its own modifier.
     */
    public static int selectCustomModifier(int mainKeyCode,
                                           int[] pressedCodes,
                                           boolean[] stillDown,
                                           boolean[] registeredCustomModifier) {
        if (pressedCodes == null || stillDown == null || registeredCustomModifier == null) {
            return UNKNOWN_CODE;
        }
        if (stillDown.length != pressedCodes.length || registeredCustomModifier.length != pressedCodes.length) {
            return UNKNOWN_CODE;
        }
        for (int index = pressedCodes.length - 1; index >= 0; index--) {
            int code = pressedCodes[index];
            if (!isUsableCustomModifierCode(code)) {
                continue;
            }
            if (code == mainKeyCode) {
                continue;
            }
            if (!stillDown[index] || !registeredCustomModifier[index]) {
                continue;
            }
            return code;
        }
        return UNKNOWN_CODE;
    }

    /**
     * Builds the stored value for one {@code key_<name>} line. The main key is
     * first and the custom modifier key second; standard Forge modifiers keep
     * their normal {@code main:CONTROL|SHIFT|ALT} shape.
     */
    public static String buildStoredValue(String mainKeyName, String customModifierName) {
        return mainKeyName + ":" + customModifierName;
    }

    /**
     * Splits a stored value into main-key name and modifier token. Returns null
     * for values that are not exactly {@code name:token}; colons inside a name
     * are not valid for either key names or Forge modifiers.
     */
    public static String[] splitStoredValue(String value) {
        if (value == null) {
            return null;
        }
        int first = value.indexOf(':');
        if (first <= 0 || first == value.length() - 1) {
            return null;
        }
        if (value.indexOf(':', first + 1) >= 0) {
            return null;
        }
        return new String[]{value.substring(0, first), value.substring(first + 1)};
    }
}
