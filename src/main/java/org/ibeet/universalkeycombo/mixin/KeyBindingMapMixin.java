package org.ibeet.universalkeycombo.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyBindingMap;
import org.ibeet.universalkeycombo.client.KeyComboRegistry;
import org.ibeet.universalkeycombo.client.KeyComboSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces Forge's click resolution only when at least one custom modifier is
 * configured. Otherwise the original Forge path is left in place.
 */
@Mixin(KeyBindingMap.class)
public abstract class KeyBindingMapMixin {

    @Inject(method = "lookupActive", at = @At("HEAD"), cancellable = true, remap = false)
    private void anyKeyCombo$lookupActive(InputConstants.Key keyCode,
                                           CallbackInfoReturnable<KeyMapping> cir) {
        if (keyCode == null || !KeyComboRegistry.hasAnyCustomModifier()) {
            return;
        }
        cir.setReturnValue(KeyComboSupport.resolveActive(keyCode));
    }
}
