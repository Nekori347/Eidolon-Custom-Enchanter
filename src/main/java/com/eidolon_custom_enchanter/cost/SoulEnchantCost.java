package com.eidolon_custom_enchanter.cost;

import com.eidolon_custom_enchanter.config.EcConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

/**
 * The single source of truth for what one Soul Enchantment costs.
 * <p>
 * Server side payment checks, the client side button state and the tooltip all call into here, so the price the
 * player sees can never drift away from the price that is actually taken.
 *
 * @param materialCost    how many configured material items are consumed
 * @param experienceCost  how many player experience levels are consumed
 */
public record SoulEnchantCost(int materialCost, int experienceCost) {

    public static final SoulEnchantCost FREE = new SoulEnchantCost(0, 0);

    /**
     * Computes the cost of applying {@code target} at {@code targetLevel} to {@code enchantingItem}.
     *
     * @param enchantingItem the item that is about to be enchanted
     * @param target         the enchantment that will be applied
     * @param targetLevel    the level the enchantment will end up at
     * @param lookup         the enchantment registry lookup of the current level, may be {@code null}
     * @return the cost, or {@link #FREE} when no enchantment will be applied
     */
    public static SoulEnchantCost of(ItemStack enchantingItem, Holder<Enchantment> target, int targetLevel,
                                     HolderLookup.RegistryLookup<Enchantment> lookup) {
        if (target == null || target.value() == null || targetLevel <= 0) {
            return FREE;
        }
        int anvilCost = target.value().getAnvilCost();
        EcConfig cfg = EcConfig.INSTANCE;

        int base = EcConfig.materialTierCost(anvilCost);
        int rawMaterial = base + (targetLevel - 1) * cfg.costPerLevel.get();
        int material = Math.min(cfg.maxMaterialCost.get(), Math.max(0, rawMaterial));

        int existing = 0;
        if (lookup != null && !enchantingItem.isEmpty()) {
            existing = enchantingItem.getAllEnchantments(lookup).size();
        }
        double rawExperience = Math.ceil(anvilCost * (double) targetLevel * cfg.experienceMultiplier.get())
                + (double) existing * cfg.experiencePerExistingEnchantment.get();
        int experience = (int) Math.min((double) cfg.maxExperienceCost.get(), Math.max(1.0D, rawExperience));

        return new SoulEnchantCost(material, experience);
    }

    public static SoulEnchantCost of(ItemStack enchantingItem, EnchantmentInstance instance,
                                     HolderLookup.RegistryLookup<Enchantment> lookup) {
        return instance == null ? FREE : of(enchantingItem, instance.enchantment, instance.level, lookup);
    }

    /** @return whether the player holds enough material and levels for this cost. */
    public boolean canAfford(Player player, ItemStack materialStack) {
        return materialCount(materialStack) >= materialCost && player.experienceLevel >= experienceCost;
    }

    /** @return whether {@code stack} is the item configured as enchantment material. */
    public static boolean isMaterial(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        var item = EcConfig.materialItem();
        return item != null && stack.is(item);
    }

    /** @return how many material items {@code stack} holds, zero when it is not the material. */
    public static int materialCount(ItemStack stack) {
        return isMaterial(stack) ? stack.getCount() : 0;
    }

    /** @return whether {@code stack} may be put into the Soul Enchanter at all. */
    public static boolean isValidTarget(ItemStack stack) {
        return !stack.isEmpty() && (stack.isEnchantable() || stack.isEnchanted() || stack.is(Items.ENCHANTED_BOOK));
    }
}
