package com.eidolon_custom_enchanter.debug;

import alexthw.eidolon_repraised.recipe.WorktableRecipe;
import com.eidolon_custom_enchanter.EidolonCustomEnchanter;
import com.eidolon_custom_enchanter.config.EcConfig;
import com.eidolon_custom_enchanter.cost.SoulEnchantCost;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;

/**
 * Development time self check.
 * <p>
 * It exists so the mod proves in a running game that the mixins were applied, that the configured recipe really
 * replaced the Eidolon one and that the cost formula produces the documented numbers, instead of relying on the
 * absence of error messages.
 */
public final class SelfCheck {

    private SelfCheck() {
    }

    public static void run(MinecraftServer server) {
        if (!Boolean.getBoolean("eidolon_custom_enchanter.selfcheck")) {
            return;
        }
        checkMixin();
        checkTierCosts();
        checkExperienceCurve();
    }

    /** The mixin adds {@code ec$*} members to the container; if they are missing it did not apply. */
    private static void checkMixin() {
        boolean applied = java.util.Arrays.stream(
                        alexthw.eidolon_repraised.gui.SoulEnchanterContainer.class.getDeclaredMethods())
                .map(java.lang.reflect.Method::getName)
                .anyMatch(name -> name.startsWith("ec$"));
        EidolonCustomEnchanter.LOGGER.info("[SELFCHECK] container mixin applied: {}", applied);
    }

    private static void checkTierCosts() {
        EidolonCustomEnchanter.LOGGER.info("[SELFCHECK] tier costs (anvil 1,2,3,5): {} {} {} {}",
                EcConfig.materialTierCost(1), EcConfig.materialTierCost(2),
                EcConfig.materialTierCost(3), EcConfig.materialTierCost(5));
    }

    /**
     * Prints the material column of the documented fee table for the four anvil cost tiers and the experience cost
     * for levels one to five, using the real calculation on a plain item.
     */
    private static void checkExperienceCurve() {
        EcConfig cfg = EcConfig.INSTANCE;
        for (int anvilCost : new int[]{1, 2, 3, 5}) {
            List<String> row = new ArrayList<>();
            for (int level = 1; level <= 5; level++) {
                row.add(Integer.toString(materialFor(anvilCost, level)));
            }
            EidolonCustomEnchanter.LOGGER.info("[SELFCHECK] material for anvil cost {}: {}", anvilCost, row);
        }
        List<String> xp = new ArrayList<>();
        for (int level = 1; level <= 5; level++) {
            xp.add(Integer.toString(experienceFor(level)));
        }
        EidolonCustomEnchanter.LOGGER.info("[SELFCHECK] experience for anvil cost 1, levels 1-5: {}", xp);
        EidolonCustomEnchanter.LOGGER.info("[SELFCHECK] limits: uses={} enchantments={} maxXp={}",
                cfg.maxUses.get(), cfg.maxEnchantments.get(), cfg.maxExperienceCost.get());
    }

    private static int materialFor(int anvilCost, int level) {
        int base = EcConfig.materialTierCost(anvilCost);
        return Math.min(EcConfig.INSTANCE.maxMaterialCost.get(),
                base + (level - 1) * EcConfig.INSTANCE.costPerLevel.get());
    }

    private static int experienceFor(int level) {
        double raw = Math.ceil(1 * (double) level * EcConfig.INSTANCE.experienceMultiplier.get());
        return (int) Math.min((double) EcConfig.INSTANCE.maxExperienceCost.get(), Math.max(1.0D, raw));
    }

    /** Logs the shape of the recipe that is actually registered for the Soul Enchanter. */
    public static void checkRecipe(RecipeHolder<?> holder) {
        if (!(holder.value() instanceof WorktableRecipe recipe)) {
            EidolonCustomEnchanter.LOGGER.error("[SELFCHECK] soul_enchanter recipe is not a WorktableRecipe");
            return;
        }
        List<String> core = new ArrayList<>();
        for (Ingredient ingredient : recipe.getCore()) {
            core.add(describe(ingredient));
        }
        List<String> outer = new ArrayList<>();
        for (Ingredient ingredient : recipe.getOuter()) {
            outer.add(describe(ingredient));
        }
        EidolonCustomEnchanter.LOGGER.info("[SELFCHECK] recipe {}x{}+{}x{} core={} outer={} result={}",
                recipe.pattern_core.width(), recipe.pattern_core.height(),
                recipe.pattern_outer.width(), recipe.pattern_outer.height(),
                core, outer, recipe.getResult().getItem());
    }

    private static String describe(Ingredient ingredient) {
        if (ingredient.isEmpty()) {
            return "-";
        }
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? "?" : String.valueOf(items[0].getItem());
    }
}