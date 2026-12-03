package com.eidolon_custom_enchanter.mixin;

import alexthw.eidolon_repraised.gui.SoulEnchanterContainer;
import com.eidolon_custom_enchanter.config.EcConfig;
import com.eidolon_custom_enchanter.cost.SoulEnchantCost;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * Takes over the payment and the two limits of the Eidolon Soul Enchanter without touching candidate generation,
 * enchantment application, the statistics, the sound, the seed refresh or the save data.
 * <ul>
 *   <li>the two Eidolon limits are read from this mod's config instead of the Eidolon config file,</li>
 *   <li>the material gate and the material payment use the configured material and the shared
 *       {@link SoulEnchantCost} calculation,</li>
 *   <li>the experience gate and the experience payment use the same number, and the payment still goes through
 *       {@code Player#onEnchantmentPerformed} so the vanilla seed refresh keeps working.</li>
 * </ul>
 */
@Mixin(SoulEnchanterContainer.class)
public abstract class SoulEnchanterContainerMixin {

    /** Cost fixed when the button was pressed, used by the payment lambda that runs one tick later. */
    @Unique
    private SoulEnchantCost ec$pendingCost = SoulEnchantCost.FREE;

    // ---------------------------------------------------------------------------------------------
    // Eidolon limits -> our config
    // ---------------------------------------------------------------------------------------------

    @Redirect(
            method = "hasValidEnchantmentAmount",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/common/ModConfigSpec$ConfigValue;get()Ljava/lang/Object;")
    )
    private Object ec$readMaxEnchantments(ModConfigSpec.ConfigValue<Integer> original) {
        return EcConfig.INSTANCE.maxEnchantments.get();
    }

    @Redirect(
            method = "canSoulEnchant",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/common/ModConfigSpec$ConfigValue;get()Ljava/lang/Object;"),
            require = 2
    )
    private Object ec$readMaxUses(ModConfigSpec.ConfigValue<Integer> original) {
        return EcConfig.INSTANCE.maxUses.get();
    }

    @Redirect(
            method = "incrementSoulEnchant",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/common/ModConfigSpec$ConfigValue;get()Ljava/lang/Object;")
    )
    private Object ec$readMaxUsesForIncrement(ModConfigSpec.ConfigValue<Integer> original) {
        return EcConfig.INSTANCE.maxUses.get();
    }

    /**
     * Replaces the {@code Registry.SOUL_SHARD.get()} identity test in {@code quickMoveStack}, so Shift clicking
     * sends the configured material into the material slot and stops sending soul shards.
     *
     * @param holder the vanilla soul shard holder, unused
     * @return the configured material item, which the surrounding {@code ==} compares against the stack item
     */
    @Redirect(
            method = "quickMoveStack",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/registries/DeferredHolder;get()Ljava/lang/Object;")
    )
    private Object ec$configuredMaterial(DeferredHolder<?, ?> holder) {
        Item item = EcConfig.materialItem();
        // A broken material id must not silently fall back to the vanilla soul shard: nothing matches then, which
        // is the same answer SoulEnchantCost.isMaterial gives the slot, so GUI and quick transfer stay consistent.
        return item == null ? Items.AIR : item;
    }

    // ---------------------------------------------------------------------------------------------
    // Payment
    // ---------------------------------------------------------------------------------------------

    /**
     * Replaces {@code Math.min(5, worldClue[id])}. That value is used both as the affordability gate and as the
     * amount handed to {@code onEnchantmentPerformed}, so returning the computed experience cost fixes the gate and
     * the payment at once and keeps them identical.
     */
    @ModifyExpressionValue(
            method = "clickMenuButton",
            at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(II)I")
    )
    private int ec$useExperienceCost(int original, Player player, int id) {
        SoulEnchantCost cost = this.ec$computeCost(player, id);
        this.ec$pendingCost = cost;
        if (cost.experienceCost() <= 0) {
            return original;
        }
        // Creative mode keeps the free enchantment behaviour of the original screen.
        return player.getAbilities().instabuild ? 0 : cost.experienceCost();
    }

    /**
     * Replaces the "at least one soul shard" gate with the real material check: the stack has to be the configured
     * item and has to hold at least the computed amount. The redirect only rewrites the predicate, so the original
     * surrounding {@code ||} still grants the free creative mode path.
     *
     * @param material the stack currently sitting in the material slot
     * @return true exactly when the payment must be refused
     */
    @Redirect(
            method = "clickMenuButton",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z", ordinal = 0)
    )
    private boolean ec$hasEnoughMaterial(ItemStack material) {
        int cost = this.ec$pendingCost.materialCost();
        if (cost <= 0) {
            return material.isEmpty(); // nothing to charge: keep the vanilla decision
        }
        return SoulEnchantCost.materialCount(material) < cost;
    }

    /** Replaces {@code soulShards.shrink(1)} with the configured material amount. */
    @Redirect(
            method = "lambda$clickMenuButton$1",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V")
    )
    private void ec$payMaterial(ItemStack material, int original) {
        int cost = this.ec$pendingCost.materialCost();
        if (cost > 0 && SoulEnchantCost.isMaterial(material)) {
            material.shrink(cost);
        }
    }

    /** Drops the fixed cost once the enchantment has been applied, so the next one is priced from scratch. */
    @Inject(method = "lambda$clickMenuButton$1", at = @At("RETURN"))
    private void ec$clearPendingCost(CallbackInfo ci) {
        this.ec$pendingCost = SoulEnchantCost.FREE;
    }

    /**
     * Computes the cost of enchantment option {@code id} from the current slot contents.
     *
     * @return the cost, or {@link SoulEnchantCost#FREE} when the option holds no valid enchantment
     */
    @Unique
    private SoulEnchantCost ec$computeCost(Player player, int id) {
        if (id < 0 || id > 2) {
            return SoulEnchantCost.FREE;
        }
        SoulEnchanterContainer self = (SoulEnchanterContainer) (Object) this;
        int clueId = self.enchantClue[id];
        int level = self.worldClue[id];
        if (clueId < 0 || level <= 0) {
            return SoulEnchantCost.FREE;
        }
        ItemStack target = ((AbstractContainerMenu) (Object) this).getSlot(0).getItem();
        Registry<Enchantment> registry = player.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        HolderLookup.RegistryLookup<Enchantment> lookup =
                player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Optional<Holder.Reference<Enchantment>> enchantment = registry.getHolder(clueId);
        return enchantment.map(holder -> SoulEnchantCost.of(target, holder, level, lookup))
                .orElse(SoulEnchantCost.FREE);
    }
}