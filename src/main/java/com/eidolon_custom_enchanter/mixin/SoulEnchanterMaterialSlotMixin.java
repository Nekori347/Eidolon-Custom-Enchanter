package com.eidolon_custom_enchanter.mixin;

import com.eidolon_custom_enchanter.cost.SoulEnchantCost;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fixes the material slot of the Eidolon Soul Enchanter.
 * <p>
 * The original slot is an anonymous subclass of {@code Slot} that accepts exactly
 * {@code Registry.SOUL_SHARD}. That check is the only identity test on the material in the GUI, so it is replaced
 * here by the item configured in this mod. Mouse placement, taking the stack back out and Shift quick transfer all
 * go through {@code Slot#mayPlace}, which is why one hook covers every insertion path.
 * <p>
 * The target is addressed by name because the class is a package private anonymous inner class.
 */
@Mixin(targets = "alexthw.eidolon_repraised.gui.SoulEnchanterContainer$3")
public abstract class SoulEnchanterMaterialSlotMixin {

    /**
     * Replaces {@code stack.getItem() == Registry.SOUL_SHARD.get()} with the configured material.
     *
     * @param stack the stack the player tries to put in
     * @param cir   receives {@code false} for every item that is not the configured material
     */
    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void ec$mayPlace(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(SoulEnchantCost.isMaterial(stack));
    }
}
