package org.ibeet.universalkeycombo.mixin;

import net.minecraft.client.Options;
import org.ibeet.universalkeycombo.client.KeyComboOptionsFile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Restores and preserves the second key of custom combos in {@code options.txt}.
 * Vanilla/Forge still read and write the main key lines; this runs after them.
 */
@Mixin(Options.class)
public abstract class OptionsMixin {

    @Inject(method = {"load", "m_92140_"}, at = @At("TAIL"), remap = false)
    private void anyKeyCombo$afterLoad(CallbackInfo ci) {
        Options self = (Options) (Object) this;
        KeyComboOptionsFile.load(self.getFile(), self.keyMappings);
    }

    @Inject(method = {"save", "m_92169_"}, at = @At("TAIL"), remap = false)
    private void anyKeyCombo$afterSave(CallbackInfo ci) {
        Options self = (Options) (Object) this;
        KeyComboOptionsFile.save(self.getFile(), self);
    }
}
