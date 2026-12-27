package org.ibeet.universalkeycombo.mixin;

import net.minecraft.client.KeyboardHandler;
import org.ibeet.universalkeycombo.client.KeyComboTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Feeds keyboard press/release events into the modifier priority tracker.
 * The tracker only remembers press order; actual held state is polled from
 * GLFW, so stale entries cannot keep a modifier active.
 */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {

    @Inject(method = {"keyPress", "m_90893_"}, at = @At("HEAD"), remap = false)
    private void anyKeyCombo$trackKey(long window, int key, int scanCode, int action, int modifiers,
                                      CallbackInfo ci) {
        KeyComboTracker.onKeyEvent(key, scanCode, action);
    }
}
