package org.ibeet.universalkeycombo.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraftforge.client.extensions.IForgeKeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;

import java.util.List;

/**
 * Bridges the pure combo rules and the Forge key binding classes.
 */
public final class KeyComboSupport {

    private KeyComboSupport() {
    }

    public static InputConstants.Key getCustomModifier(IForgeKeyMapping mapping) {
        if (mapping instanceof KeyComboAccess) {
            return ((KeyComboAccess) mapping).anyKeyCombo$getCustomModifier();
        }
        return null;
    }

    public static void setCustomCombo(KeyMapping mapping, InputConstants.Key customModifier, InputConstants.Key mainKey) {
        if (mapping instanceof KeyComboAccess) {
            ((KeyComboAccess) mapping).anyKeyCombo$setCustomCombo(customModifier, mainKey);
        }
    }

    public static boolean isUsableCustomModifier(InputConstants.Key key) {
        return key != null
                && key.getType() == InputConstants.Type.KEYSYM
                && KeyComboRules.isUsableCustomModifierCode(key.getValue());
    }

    public static boolean isKeyDown(InputConstants.Key key) {
        if (key == null || key.getType() != InputConstants.Type.KEYSYM) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.getWindow() == null) {
            return false;
        }
        return InputConstants.isKeyDown(minecraft.getWindow().getWindow(), key.getValue());
    }

    public static boolean modifierMatchesKey(IForgeKeyMapping mapping, InputConstants.Key key) {
        InputConstants.Key custom = getCustomModifier(mapping);
        if (custom != null) {
            return custom.equals(key);
        }
        return mapping.getKeyModifier().matches(key);
    }

    public static boolean sameModifier(IForgeKeyMapping first, IForgeKeyMapping second) {
        InputConstants.Key firstCustom = getCustomModifier(first);
        InputConstants.Key secondCustom = getCustomModifier(second);
        if (firstCustom != null || secondCustom != null) {
            return firstCustom != null && secondCustom != null && firstCustom.equals(secondCustom);
        }
        return first.getKeyModifier() == second.getKeyModifier();
    }

    public static boolean isNoModifier(IForgeKeyMapping mapping) {
        return getCustomModifier(mapping) == null && mapping.getKeyModifier() == KeyModifier.NONE;
    }

    /**
     * Mirrors Forge's {@code KeyMapping.same} with arbitrary modifiers added to
     * the comparisons. Only called when at least one side has a custom modifier.
     */
    public static boolean sameBinding(IForgeKeyMapping first, IForgeKeyMapping second) {
        boolean contextsConflict = first.getKeyConflictContext().conflicts(second.getKeyConflictContext())
                || second.getKeyConflictContext().conflicts(first.getKeyConflictContext());
        if (contextsConflict) {
            if (modifierMatchesKey(first, second.getKey()) || modifierMatchesKey(second, first.getKey())) {
                return true;
            }
            if (first.getKey().equals(second.getKey())) {
                return sameModifier(first, second)
                        || (first.getKeyConflictContext().conflicts(KeyConflictContext.IN_GAME)
                        && (isNoModifier(first) || isNoModifier(second)));
            }
        }
        return first.getKey().equals(second.getKey());
    }

    public static boolean hasKeyModifierConflict(IForgeKeyMapping first, IForgeKeyMapping second) {
        boolean contextsConflict = first.getKeyConflictContext().conflicts(second.getKeyConflictContext())
                || second.getKeyConflictContext().conflicts(first.getKeyConflictContext());
        return contextsConflict
                && (modifierMatchesKey(first, second.getKey()) || modifierMatchesKey(second, first.getKey()));
    }

    public static Component formatCombo(InputConstants.Key customModifier, InputConstants.Key mainKey) {
        return new TranslatableComponent("key.universal_key_combo.combo",
                customModifier.getDisplayName(), mainKey.getDisplayName());
    }

    /**
     * Resolves the binding that a click on {@code keyCode} should activate.
     *
     * <p>Standard modifiers keep Forge's priority exactly: the active standard
     * bucket is searched first (unless the pressed key is that modifier itself),
     * then the unmodified bucket. Custom modifiers are considered only when no
     * standard modifier is active, and only for the single most recently
     * pressed registered custom modifier.</p>
     */
    public static KeyMapping resolveActive(InputConstants.Key keyCode) {
        List<KeyMapping> mappings = KeyComboRegistry.snapshot();
        KeyModifier activeStandard = KeyModifier.getActiveModifier();
        if (activeStandard != KeyModifier.NONE) {
            if (!activeStandard.matches(keyCode)) {
                KeyMapping standard = findStandard(mappings, activeStandard, keyCode);
                if (standard != null) {
                    return standard;
                }
            }
            return findUnmodified(mappings, keyCode);
        }

        InputConstants.Key selectedCustom = KeyComboTracker.selectedCustomModifier(keyCode);
        if (selectedCustom != null) {
            KeyMapping custom = findCustom(mappings, selectedCustom, keyCode);
            if (custom != null) {
                return custom;
            }
        }
        return findUnmodified(mappings, keyCode);
    }

    private static KeyMapping findStandard(List<KeyMapping> mappings,
                                           KeyModifier modifier,
                                           InputConstants.Key keyCode) {
        for (KeyMapping mapping : mappings) {
            if (mapping.getKeyModifier() != modifier || getCustomModifier(mapping) != null) {
                continue;
            }
            if (mapping.isActiveAndMatches(keyCode)) {
                return mapping;
            }
        }
        return null;
    }

    private static KeyMapping findCustom(List<KeyMapping> mappings,
                                         InputConstants.Key customModifier,
                                         InputConstants.Key keyCode) {
        for (KeyMapping mapping : mappings) {
            if (mapping.getKeyModifier() != KeyModifier.NONE
                    || getCustomModifier(mapping) == null
                    || !customModifier.equals(getCustomModifier(mapping))
                    || !keyCode.equals(mapping.getKey())) {
                continue;
            }
            if (mapping.getKeyConflictContext().isActive()) {
                return mapping;
            }
        }
        return null;
    }

    private static KeyMapping findUnmodified(List<KeyMapping> mappings, InputConstants.Key keyCode) {
        for (KeyMapping mapping : mappings) {
            if (mapping.getKeyModifier() != KeyModifier.NONE || getCustomModifier(mapping) != null) {
                continue;
            }
            if (mapping.isActiveAndMatches(keyCode)) {
                return mapping;
            }
        }
        return null;
    }
}
