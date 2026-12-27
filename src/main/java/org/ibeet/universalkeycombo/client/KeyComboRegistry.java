package org.ibeet.universalkeycombo.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Keeps every constructed {@link KeyMapping} in construction order.
 *
 * <p>Forge's {@code KeyBindingMap} buckets are keyed by the fixed
 * {@code KeyModifier} enum. Arbitrary-key modifiers cannot be added to that
 * enum, so click resolution scans this registry instead. The registry is only
 * used once at least one binding has a custom modifier; with no custom
 * modifiers the stock Forge lookup path runs unchanged.</p>
 */
public final class KeyComboRegistry {

    private static final List<KeyMapping> KEY_MAPPINGS = new CopyOnWriteArrayList<>();

    private KeyComboRegistry() {
    }

    public static void register(KeyMapping mapping) {
        if (mapping != null && !KEY_MAPPINGS.contains(mapping)) {
            KEY_MAPPINGS.add(mapping);
        }
    }

    public static List<KeyMapping> snapshot() {
        return KEY_MAPPINGS;
    }

    public static boolean hasAnyCustomModifier() {
        for (KeyMapping mapping : KEY_MAPPINGS) {
            if (KeyComboSupport.getCustomModifier(mapping) != null) {
                return true;
            }
        }
        return false;
    }

    public static boolean isRegisteredCustomModifier(InputConstants.Key key) {
        if (key == null) {
            return false;
        }
        for (KeyMapping mapping : KEY_MAPPINGS) {
            InputConstants.Key modifier = KeyComboSupport.getCustomModifier(mapping);
            if (modifier != null && modifier.equals(key)) {
                return true;
            }
        }
        return false;
    }
}
