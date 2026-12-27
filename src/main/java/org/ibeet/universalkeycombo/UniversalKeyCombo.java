package org.ibeet.universalkeycombo;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Universal Key Combo Patch (万用组合键补丁) — 1.18.2 / Forge 40.3.11, client only.
 *
 * <p>Extends Forge's key binding modifier system so that any keyboard key, not
 * only Ctrl / Shift / Alt, can act as the modifier of a key binding. One
 * arbitrary-key modifier and one main key per binding, with the same trigger,
 * held-state, display and conflict rules as Forge's standard modifiers.</p>
 *
 * <p>1.18.2's {@code @Mod} has no {@code dist} element. This entry point
 * deliberately references no client-only classes; the mixin config is
 * client-only.</p>
 */
@Mod(UniversalKeyCombo.MOD_ID)
public final class UniversalKeyCombo {

    public static final String MOD_ID = "universal_key_combo";

    private static final Logger LOGGER = LogUtils.getLogger();

    public UniversalKeyCombo() {
        LOGGER.info("[universal_key_combo] v{} loaded - any keyboard key can now act as a Forge key binding modifier",
                UniversalKeyComboMetadata.MOD_VERSION);
    }
}
