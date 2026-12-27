package org.ibeet.universalkeycombo.client;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Duck interface implemented by the {@code KeyMapping} mixin.
 *
 * <p>Holds the optional arbitrary-key modifier for one binding. A binding with
 * a custom modifier keeps Forge's {@code KeyModifier.NONE} so that the normal
 * Ctrl / Shift / Alt buckets and their serialization remain untouched.</p>
 */
public interface KeyComboAccess {

    InputConstants.Key anyKeyCombo$getCustomModifier();

    void anyKeyCombo$setCustomModifier(InputConstants.Key key);

    void anyKeyCombo$clearCustomModifier();

    /**
     * Replaces the binding with a custom combo. The main key is installed
     * through the normal Forge setter first so the binding map stays correct;
     * the custom modifier is attached afterwards.
     */
    void anyKeyCombo$setCustomCombo(InputConstants.Key customModifier, InputConstants.Key mainKey);
}
