package com.eidolon_custom_enchanter.config;

import com.eidolon_custom_enchanter.EidolonCustomEnchanter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Cross field checks that {@code ModConfigSpec} cannot express on its own.
 * <p>
 * Every problem is reported with its translation key, the offending values and a plain English sentence, so a
 * pack author finds it in the log even on a dedicated server, where the client language files are not loaded.
 * The keys are the ones shipped in {@code assets/eidolon_custom_enchanter/lang}.
 */
public final class ConfigValidator {

    /** Problems of the last validation run, as {@code key -> arguments}. */
    private static final List<Problem> PROBLEMS = new ArrayList<>();

    private ConfigValidator() {
    }

    public static void validate() {
        PROBLEMS.clear();
        EcConfig cfg = EcConfig.INSTANCE;

        Item material = EcConfig.materialItem();
        if (material == null) {
            problems("config.eidolon_custom_enchanter.error.material_missing",
                    "material.item does not name an existing item: " + cfg.materialItem.get(),
                    cfg.materialItem.get());
        } else {
            int stackSize = new ItemStack(material).getMaxStackSize();
            if (cfg.maxMaterialCost.get() > stackSize) {
                problems("config.eidolon_custom_enchanter.error.material_stack",
                        "material.maxCost (" + cfg.maxMaterialCost.get()
                                + ") is larger than the stack size of the material item (" + stackSize + ")",
                        cfg.maxMaterialCost.get(), stackSize);
            }
        }

        if (cfg.experienceMultiplier.get() <= 0.0D) {
            problems("config.eidolon_custom_enchanter.error.multiplier",
                    "experience.costMultiplier must be greater than zero, got " + cfg.experienceMultiplier.get(),
                    cfg.experienceMultiplier.get());
        }

        if (!hasCoreIngredient()) {
            problems("config.eidolon_custom_enchanter.error.recipe_core_empty",
                    "The Soul Enchanter recipe needs at least one core ingredient.");
        }

        if (!hasOuterReagent()) {
            problems("config.eidolon_custom_enchanter.error.recipe_outer_empty",
                    "The Soul Enchanter recipe needs at least one outer reagent, but outerTop, outerRight, "
                            + "outerBottom and outerLeft are all empty.");
        }

        for (Map.Entry<String, ModConfigSpec.ConfigValue<String>> slot : recipeSlots(cfg)) {
            String value = slot.getValue().get();
            if (!value.isEmpty() && EcConfig.recipeItem(slot.getValue()).isEmpty()) {
                problems("config.eidolon_custom_enchanter.error.recipe_item",
                        "recipe." + slot.getKey() + " does not name an existing item: " + value,
                        slot.getKey(), value);
            }
        }

        if (PROBLEMS.isEmpty()) {
            EidolonCustomEnchanter.LOGGER.info("Soul Enchanter configuration validated.");
        } else {
            for (Problem problem : PROBLEMS) {
                EidolonCustomEnchanter.LOGGER.error("[eidolon_custom_enchanter] {} ({}): {}", problem.key(),
                        problem.translationArguments(), problem.message());
            }
        }
    }

    /**
     * @return whether the configured recipe can be built. Empty strings are valid empty slots, but any non empty
     *         item id that cannot be resolved to an item invalidates the whole recipe, and the outer ring must still
     *         hold at least one valid material.
     */
    public static boolean isRecipeValid() {
        EcConfig cfg = EcConfig.INSTANCE;
        for (Map.Entry<String, ModConfigSpec.ConfigValue<String>> slot : recipeSlots(cfg)) {
            String value = slot.getValue().get();
            if (!value.isEmpty() && EcConfig.recipeItem(slot.getValue()).isEmpty()) {
                return false;
            }
        }
        return hasCoreIngredient() && hasOuterReagent();
    }

    /** @return whether at least one of the four outer ring slots names a non empty item. */
    private static boolean hasCoreIngredient() {
        EcConfig cfg = EcConfig.INSTANCE;
        return !(cfg.topLeft.get().isEmpty() && cfg.topCenter.get().isEmpty() && cfg.topRight.get().isEmpty()
                && cfg.middleLeft.get().isEmpty() && cfg.middleCenter.get().isEmpty() && cfg.middleRight.get().isEmpty()
                && cfg.bottomLeft.get().isEmpty() && cfg.bottomCenter.get().isEmpty() && cfg.bottomRight.get().isEmpty());
    }

    private static boolean hasOuterReagent() {
        EcConfig cfg = EcConfig.INSTANCE;
        return !(cfg.outerTop.get().isEmpty() && cfg.outerRight.get().isEmpty()
                && cfg.outerBottom.get().isEmpty() && cfg.outerLeft.get().isEmpty());
    }

    public static List<Problem> problems() {
        return List.copyOf(PROBLEMS);
    }

    private static void problems(String key, String message, Object... arguments) {
        PROBLEMS.add(new Problem(key, arguments, message));
    }

    private static List<Map.Entry<String, ModConfigSpec.ConfigValue<String>>> recipeSlots(EcConfig cfg) {
        return List.of(
                Map.entry("topLeft", cfg.topLeft),
                Map.entry("topCenter", cfg.topCenter),
                Map.entry("topRight", cfg.topRight),
                Map.entry("middleLeft", cfg.middleLeft),
                Map.entry("middleCenter", cfg.middleCenter),
                Map.entry("middleRight", cfg.middleRight),
                Map.entry("bottomLeft", cfg.bottomLeft),
                Map.entry("bottomCenter", cfg.bottomCenter),
                Map.entry("bottomRight", cfg.bottomRight),
                Map.entry("outerTop", cfg.outerTop),
                Map.entry("outerRight", cfg.outerRight),
                Map.entry("outerBottom", cfg.outerBottom),
                Map.entry("outerLeft", cfg.outerLeft)
        );
    }

    /**
     * One configuration problem.
     *
     * @param key                  translation key of the message
     * @param translationArguments arguments for that key
     * @param message              plain English text for the server log
     */
    public record Problem(String key, Object[] translationArguments, String message) {
    }
}
