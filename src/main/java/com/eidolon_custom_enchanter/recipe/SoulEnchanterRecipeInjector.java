package com.eidolon_custom_enchanter.recipe;

import alexthw.eidolon_repraised.recipe.WorktableRecipe;
import alexthw.eidolon_repraised.registries.Registry;
import com.eidolon_custom_enchanter.EidolonCustomEnchanter;
import com.eidolon_custom_enchanter.config.ConfigValidator;
import com.eidolon_custom_enchanter.config.EcConfig;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Replaces the single {@code eidolon_repraised:soul_enchanter} worktable recipe with one built from configuration.
 * <p>
 * The recipe is installed at server startup and after {@code /reload}, before the server sends recipes.
 * Joining players receive the existing recipe without rebuilding the manager.
 * <p>
 * The outer ring is always a 4 by 1 pattern in the fixed order top, right, bottom, left. Empty slots stay in the
 * list as {@link Ingredient#EMPTY} at their index, so an empty side never shifts the other reagents around.
 */
public final class SoulEnchanterRecipeInjector {

    public static final ResourceLocation RECIPE_ID =
            ResourceLocation.fromNamespaceAndPath("eidolon_repraised", "soul_enchanter");

    private SoulEnchanterRecipeInjector() {
    }

    /** @return whether the Soul Enchanter recipe is present in {@code manager}. */
    public static boolean hasRecipe(RecipeManager manager) {
        return manager.byKey(RECIPE_ID).isPresent();
    }

    /** @return the configured recipe, or {@code null} when the configuration cannot produce a valid one. */
    public static RecipeHolder<WorktableRecipe> build() {
        if (!ConfigValidator.isRecipeValid()) {
            return null;
        }
        EcConfig cfg = EcConfig.INSTANCE;

        NonNullList<Ingredient> core = NonNullList.withSize(9, Ingredient.EMPTY);
        core.set(0, ingredient(cfg.topLeft));
        core.set(1, ingredient(cfg.topCenter));
        core.set(2, ingredient(cfg.topRight));
        core.set(3, ingredient(cfg.middleLeft));
        core.set(4, ingredient(cfg.middleCenter));
        core.set(5, ingredient(cfg.middleRight));
        core.set(6, ingredient(cfg.bottomLeft));
        core.set(7, ingredient(cfg.bottomCenter));
        core.set(8, ingredient(cfg.bottomRight));

        // Fixed order: top, right, bottom, left. Empty entries keep their index.
        NonNullList<Ingredient> outer = NonNullList.withSize(4, Ingredient.EMPTY);
        outer.set(0, ingredient(cfg.outerTop));
        outer.set(1, ingredient(cfg.outerRight));
        outer.set(2, ingredient(cfg.outerBottom));
        outer.set(3, ingredient(cfg.outerLeft));

        ShapedRecipePattern corePattern = buildCorePattern(core);
        if (corePattern == null) {
            return null;
        }
        ShapedRecipePattern outerPattern = new ShapedRecipePattern(4, 1, outer, Optional.empty());

        ItemStack result = new ItemStack(Registry.SOUL_ENCHANTER.get());
        return new RecipeHolder<>(RECIPE_ID, new WorktableRecipe(corePattern, outerPattern, result));
    }

    /**
     * Uses the vanilla shaped-pattern factory so the core and the worktable's crafting input trim empty edges
     * the same way. Spaces inside the occupied rectangle remain empty ingredients.
     */
    private static ShapedRecipePattern buildCorePattern(List<Ingredient> core) {
        Map<Character, Ingredient> symbols = new HashMap<>();
        List<String> rows = new ArrayList<>(3);
        for (int y = 0; y < 3; y++) {
            StringBuilder row = new StringBuilder(3);
            for (int x = 0; x < 3; x++) {
                int slot = y * 3 + x;
                Ingredient ingredient = core.get(slot);
                if (ingredient.isEmpty()) {
                    row.append(' ');
                } else {
                    char symbol = (char) ('A' + slot);
                    symbols.put(symbol, ingredient);
                    row.append(symbol);
                }
            }
            rows.add(row.toString());
        }
        return symbols.isEmpty() ? null : ShapedRecipePattern.of(symbols, rows);
    }

    private static Ingredient ingredient(ModConfigSpec.ConfigValue<String> value) {
        Optional<Item> item = EcConfig.recipeItem(value);
        return item.map(i -> Ingredient.of(new ItemStack(i))).orElse(Ingredient.EMPTY);
    }

    /**
     * Swaps only the Soul Enchanter recipe, keeping its position if the id already exists.
     *
     * @param manager the live recipe manager of the running server
     */
    public static void inject(RecipeManager manager) {
        RecipeHolder<WorktableRecipe> holder = build();
        if (holder == null) {
            EidolonCustomEnchanter.LOGGER.error(
                    "Soul Enchanter recipe left untouched: the recipe configuration is invalid. Check the log for "
                            + "the specific [eidolon_custom_enchanter] config error and fix it before reloading.");
            return;
        }

        List<RecipeHolder<?>> recipes = new ArrayList<>(manager.getOrderedRecipes());
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).id().equals(RECIPE_ID)) {
                recipes.set(i, holder);
                manager.replaceRecipes(recipes);
                return;
            }
        }
        recipes.add(holder);
        manager.replaceRecipes(recipes);
    }
}