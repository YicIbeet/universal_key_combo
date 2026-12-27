package org.ibeet.universalkeycombo.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import org.ibeet.universalkeycombo.client.KeyComboAccess;
import org.ibeet.universalkeycombo.client.KeyComboRegistry;
import org.ibeet.universalkeycombo.client.KeyComboSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds an optional arbitrary-key modifier to each {@link KeyMapping}.
 *
 * <p>The binding keeps {@code KeyModifier.NONE}; Forge's standard buckets are
 * untouched. The custom modifier is stored in a mixin-added field and exposed
 * through {@link KeyComboAccess}.</p>
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin implements KeyComboAccess {

    @Unique
    private InputConstants.Key anyKeyCombo$customModifier;

    @Inject(
            method = "<init>(Ljava/lang/String;Lcom/mojang/blaze3d/platform/InputConstants$Type;ILjava/lang/String;)V",
            at = @At("TAIL"),
            remap = false
    )
    private void anyKeyCombo$onConstruct(String description,
                                         InputConstants.Type type,
                                         int keyCode,
                                         String category,
                                         CallbackInfo ci) {
        KeyComboRegistry.register((KeyMapping) (Object) this);
    }

    @Inject(
            method = "<init>(Ljava/lang/String;Lnet/minecraftforge/client/settings/IKeyConflictContext;Lnet/minecraftforge/client/settings/KeyModifier;Lcom/mojang/blaze3d/platform/InputConstants$Key;Ljava/lang/String;)V",
            at = @At("TAIL"),
            remap = false
    )
    private void anyKeyCombo$onConstructForge(String description,
                                              IKeyConflictContext context,
                                              KeyModifier modifier,
                                              InputConstants.Key keyCode,
                                              String category,
                                              CallbackInfo ci) {
        KeyComboRegistry.register((KeyMapping) (Object) this);
    }

    @Override
    public InputConstants.Key anyKeyCombo$getCustomModifier() {
        return this.anyKeyCombo$customModifier;
    }

    @Override
    public void anyKeyCombo$setCustomModifier(InputConstants.Key key) {
        this.anyKeyCombo$customModifier = key;
    }

    @Override
    public void anyKeyCombo$clearCustomModifier() {
        this.anyKeyCombo$customModifier = null;
    }

    @Override
    public void anyKeyCombo$setCustomCombo(InputConstants.Key customModifier, InputConstants.Key mainKey) {
        KeyMapping self = (KeyMapping) (Object) this;
        self.setKeyModifierAndCode(KeyModifier.NONE, mainKey);
        this.anyKeyCombo$customModifier = customModifier;
    }

    @Inject(method = "setKeyModifierAndCode", at = @At("HEAD"), remap = false)
    private void anyKeyCombo$clearCustomOnModifierSet(KeyModifier keyModifier,
                                                       InputConstants.Key keyCode,
                                                       CallbackInfo ci) {
        this.anyKeyCombo$customModifier = null;
    }

    @Inject(method = {"setKey", "m_90848_"}, at = @At("HEAD"), remap = false)
    private void anyKeyCombo$clearCustomOnKeySet(InputConstants.Key keyCode, CallbackInfo ci) {
        this.anyKeyCombo$customModifier = null;
    }

    @Inject(method = {"isDefault", "m_90864_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void anyKeyCombo$isNotDefault(CallbackInfoReturnable<Boolean> cir) {
        if (this.anyKeyCombo$customModifier != null) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = {"getTranslatedKeyMessage", "m_90863_"},
            at = @At("HEAD"), cancellable = true, remap = false)
    private void anyKeyCombo$customKeyMessage(CallbackInfoReturnable<Component> cir) {
        if (this.anyKeyCombo$customModifier != null) {
            KeyMapping self = (KeyMapping) (Object) this;
            cir.setReturnValue(KeyComboSupport.formatCombo(this.anyKeyCombo$customModifier, self.getKey()));
        }
    }

    @Inject(method = {"same", "m_90850_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void anyKeyCombo$customConflict(KeyMapping other, CallbackInfoReturnable<Boolean> cir) {
        if (this.anyKeyCombo$customModifier != null || KeyComboSupport.getCustomModifier(other) != null) {
            cir.setReturnValue(KeyComboSupport.sameBinding((KeyMapping) (Object) this, other));
        }
    }
}
