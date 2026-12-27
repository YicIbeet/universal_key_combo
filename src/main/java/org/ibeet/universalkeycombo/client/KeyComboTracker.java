package org.ibeet.universalkeycombo.client;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Remembers the order in which keyboard keys were pressed so that holding two
 * custom modifiers at once still resolves deterministically. Only the most
 * recently pressed registered modifier wins, matching Forge's single-active-
 * modifier click model; held-key state itself is polled from GLFW, so this is
 * only a priority queue.
 */
public final class KeyComboTracker {

    private static final List<InputConstants.Key> PRESS_ORDER = new CopyOnWriteArrayList<>();

    private KeyComboTracker() {
    }

    public static void onKeyEvent(int keyCode, int scanCode, int action) {
        if (action != InputConstants.PRESS && action != InputConstants.RELEASE) {
            return;
        }
        InputConstants.Key key = InputConstants.getKey(keyCode, scanCode);
        if (action == InputConstants.PRESS) {
            PRESS_ORDER.remove(key);
            PRESS_ORDER.add(key);
        } else {
            PRESS_ORDER.remove(key);
        }
    }

    /**
     * Returns the custom modifier that should win for this main key, or null.
     * Standard modifiers are handled by the caller before this method.
     */
    public static InputConstants.Key selectedCustomModifier(InputConstants.Key mainKey) {
        if (mainKey == null) {
            return null;
        }
        List<InputConstants.Key> order = new ArrayList<>(PRESS_ORDER);
        int size = order.size();
        int[] codes = new int[size];
        boolean[] stillDown = new boolean[size];
        boolean[] registered = new boolean[size];
        for (int index = 0; index < size; index++) {
            InputConstants.Key key = order.get(index);
            int code = key.getType() == InputConstants.Type.KEYSYM ? key.getValue() : KeyComboRules.UNKNOWN_CODE;
            codes[index] = code;
            stillDown[index] = code >= KeyComboRules.MIN_KEYBOARD_CODE && KeyComboSupport.isKeyDown(key);
            registered[index] = KeyComboRegistry.isRegisteredCustomModifier(key);
        }
        int selected = KeyComboRules.selectCustomModifier(mainKey.getValue(), codes, stillDown, registered);
        if (selected == KeyComboRules.UNKNOWN_CODE) {
            return null;
        }
        for (InputConstants.Key key : order) {
            if (key.getType() == InputConstants.Type.KEYSYM && key.getValue() == selected) {
                return key;
            }
        }
        return null;
    }

    public static void clear() {
        PRESS_ORDER.clear();
    }
}
