package org.ibeet.universalkeycombo.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.extensions.IForgeKeyMapping;
import org.ibeet.universalkeycombo.client.KeyComboSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * Makes Forge's default key binding methods understand the custom modifier.
 *
 * <p>Forge 1.18.2's Mixin is too old for {@code @Inject} on interface default
 * methods, so the three small defaults are replaced in full. For bindings
 * without a custom modifier the logic is identical to Forge's original.</p>
 */
@Mixin(IForgeKeyMapping.class)
public interface ForgeKeyMappingMixin extends IForgeKeyMapping {

    @Overwrite(remap = false)
    default boolean isConflictContextAndModifierActive() {
        IForgeKeyMapping self = this;
        if (!self.getKeyConflictContext().isActive()) {
            return false;
        }
        InputConstants.Key customModifier = KeyComboSupport.getCustomModifier(self);
        if (customModifier != null) {
            return KeyComboSupport.isKeyDown(customModifier);
        }
        return self.getKeyModifier().isActive(self.getKeyConflictContext());
    }

    @Overwrite(remap = false)
    default boolean isActiveAndMatches(InputConstants.Key keyCode) {
        return keyCode != InputConstants.UNKNOWN
                && keyCode.equals(this.getKey())
                && this.isConflictContextAndModifierActive();
    }

    @Overwrite(remap = false)
    default boolean hasKeyModifierConflict(KeyMapping other) {
        return KeyComboSupport.hasKeyModifierConflict(this, other);
    }
}
