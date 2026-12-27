package org.ibeet.universalkeycombo.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraftforge.client.settings.KeyModifier;
import org.ibeet.universalkeycombo.client.KeyComboSupport;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets the normal Key Binds screen capture an arbitrary-key modifier.
 *
 * <p>Forge already treats Ctrl / Shift / Alt specially and keeps the
 * selection open after one of those modifiers is pressed. For any other key we
 * do the same: the first key press installs that key as a normal single binding
 * (so releasing it keeps the old single-key behaviour) and keeps the binding
 * selected; if another key is pressed while the first is still held, the first
 * becomes the custom modifier and the second becomes the main key.</p>
 */
@Mixin(KeyBindsScreen.class)
public abstract class KeyBindsScreenMixin {

    @Unique
    private InputConstants.Key anyKeyCombo$candidateModifier;

    @Unique
    private KeyMapping anyKeyCombo$candidateOwner;

    private void anyKeyCombo$resetCandidate() {
        this.anyKeyCombo$candidateModifier = null;
        this.anyKeyCombo$candidateOwner = null;
    }

    @Inject(method = {"keyPressed", "m_7933_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void anyKeyCombo$keyPressed(int keyCode, int scanCode, int modifiers,
                                        CallbackInfoReturnable<Boolean> cir) {
        KeyBindsScreen self = (KeyBindsScreen) (Object) this;
        KeyMapping selected = self.selectedKey;
        if (selected == null) {
            this.anyKeyCombo$resetCandidate();
            return;
        }

        InputConstants.Key pressed = InputConstants.getKey(keyCode, scanCode);
        boolean standardPath = keyCode == GLFW.GLFW_KEY_ESCAPE
                || KeyModifier.getActiveModifier() != KeyModifier.NONE
                || KeyModifier.isKeyCodeModifier(pressed);
        if (standardPath) {
            // Ctrl / Shift / Alt, Escape and unbinding keep Forge's original behaviour.
            this.anyKeyCombo$resetCandidate();
            return;
        }

        InputConstants.Key candidate = this.anyKeyCombo$candidateModifier;
        if (candidate != null && (this.anyKeyCombo$candidateOwner != selected
                || !KeyComboSupport.isKeyDown(candidate))) {
            candidate = null;
            this.anyKeyCombo$resetCandidate();
        }

        if (candidate != null) {
            if (candidate.equals(pressed)) {
                // A repeat of the first key is not a chord.
                cir.setReturnValue(true);
                return;
            }
            if (KeyComboSupport.isUsableCustomModifier(candidate)) {
                KeyComboSupport.setCustomCombo(selected, candidate, pressed);
                this.anyKeyCombo$resetCandidate();
                self.selectedKey = null;
                self.lastKeySelection = Util.getMillis();
                Minecraft.getInstance().options.save();
                KeyMapping.resetMapping();
                cir.setReturnValue(true);
                return;
            }
            this.anyKeyCombo$resetCandidate();
        }

        if (!KeyComboSupport.isUsableCustomModifier(pressed)) {
            return;
        }

        // Install the key immediately as a single binding but keep the binding
        // selected: holding it and pressing a second key upgrades it to a combo.
        selected.setKeyModifierAndCode(KeyModifier.NONE, pressed);
        Minecraft.getInstance().options.save();
        this.anyKeyCombo$candidateModifier = pressed;
        this.anyKeyCombo$candidateOwner = selected;
        self.lastKeySelection = Util.getMillis();
        KeyMapping.resetMapping();
        cir.setReturnValue(true);
    }

    @Inject(method = {"mouseClicked", "m_6375_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void anyKeyCombo$mouseClicked(double mouseX, double mouseY, int button,
                                          CallbackInfoReturnable<Boolean> cir) {
        KeyBindsScreen self = (KeyBindsScreen) (Object) this;
        KeyMapping selected = self.selectedKey;
        if (selected == null) {
            this.anyKeyCombo$resetCandidate();
            return;
        }

        InputConstants.Key candidate = this.anyKeyCombo$candidateModifier;
        boolean candidateReady = candidate != null
                && this.anyKeyCombo$candidateOwner == selected
                && KeyComboSupport.isKeyDown(candidate)
                && KeyModifier.getActiveModifier() == KeyModifier.NONE;
        if (candidateReady && KeyComboSupport.isUsableCustomModifier(candidate)) {
            InputConstants.Key mouseKey = InputConstants.Type.MOUSE.getOrCreate(button);
            KeyComboSupport.setCustomCombo(selected, candidate, mouseKey);
            this.anyKeyCombo$resetCandidate();
            self.selectedKey = null;
            self.lastKeySelection = Util.getMillis();
            Minecraft.getInstance().options.save();
            KeyMapping.resetMapping();
            cir.setReturnValue(true);
            return;
        }

        this.anyKeyCombo$resetCandidate();
        // Without a held custom modifier candidate, keep Forge's mouse-binding path.
    }
}
