package org.ibeet.universalkeycombo.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps custom modifiers inside the normal {@code options.txt} key lines.
 *
 * <p>Forge stores a standard combo as {@code key_<name>:<mainKey>:CONTROL}.
 * The extra-modifier line has the same two-field shape with a key name in the
 * second field: {@code key_<name>:<mainKey>:key.keyboard.j}. Forge's own loader
 * accepts the line and installs the main key with {@code KeyModifier.NONE}
 * (the unknown token falls back to NONE); this helper runs after the vanilla
 * load/save and attaches/restores the second key. Standard lines are left
 * exactly as Forge wrote them.</p>
 */
public final class KeyComboOptionsFile {

    private static final Logger LOGGER = LogUtils.getLogger();

    private KeyComboOptionsFile() {
    }

    public static void load(File file, KeyMapping[] mappings) {
        if (file == null || !file.isFile() || mappings == null) {
            return;
        }
        Map<String, KeyMapping> byName = new HashMap<>();
        for (KeyMapping mapping : mappings) {
            if (mapping != null) {
                byName.put(mapping.getName(), mapping);
            }
        }
        try {
            for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                int colon = line.indexOf(':');
                if (colon <= 4) {
                    continue;
                }
                String optionName = line.substring(0, colon).trim();
                if (!optionName.startsWith("key_")) {
                    continue;
                }
                KeyMapping mapping = byName.get(optionName.substring(4));
                if (mapping == null) {
                    continue;
                }
                String value = line.substring(colon + 1).trim();
                String[] parts = KeyComboRules.splitStoredValue(value);
                if (parts == null || KeyComboRules.isStandardModifierToken(parts[1])) {
                    continue;
                }
                InputConstants.Key customModifier;
                InputConstants.Key mainKey;
                try {
                    customModifier = InputConstants.getKey(parts[1]);
                    mainKey = InputConstants.getKey(parts[0]);
                } catch (RuntimeException ignored) {
                    continue;
                }
                if (!KeyComboSupport.isUsableCustomModifier(customModifier)
                        || !mapping.getKey().equals(mainKey)) {
                    continue;
                }
                KeyComboSupport.setCustomCombo(mapping, customModifier, mainKey);
            }
        } catch (IOException exception) {
            LOGGER.warn("[universal_key_combo] Could not read key combos from {}", file, exception);
        }
    }

    public static void save(File file, Options options) {
        if (file == null || !file.isFile() || options == null) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            boolean changed = false;
            for (KeyMapping mapping : options.keyMappings) {
                InputConstants.Key customModifier = KeyComboSupport.getCustomModifier(mapping);
                if (customModifier == null) {
                    continue;
                }
                String prefix = "key_" + mapping.getName() + ":";
                String replacement = prefix + mapping.getKey().getName() + ":" + customModifier.getName();
                boolean replaced = false;
                for (int index = 0; index < lines.size(); index++) {
                    if (lines.get(index).startsWith(prefix)) {
                        if (!lines.get(index).equals(replacement)) {
                            lines.set(index, replacement);
                            changed = true;
                        }
                        replaced = true;
                        break;
                    }
                }
                if (!replaced) {
                    lines.add(replacement);
                    changed = true;
                }
            }
            if (changed) {
                Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
            }
        } catch (IOException exception) {
            LOGGER.warn("[universal_key_combo] Could not write key combos to {}", file, exception);
        }
    }
}
