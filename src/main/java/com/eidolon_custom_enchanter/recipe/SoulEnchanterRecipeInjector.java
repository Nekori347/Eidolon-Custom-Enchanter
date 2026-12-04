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
import java.util.List;
import java.util.Optional;

/**
 * Replaces the single {@code eidolon_repraised:soul_enchanter} worktable recipe with one built from configuration.
 * <p>
 * The recipe is rebuilt after every resource reload and written straight into the vanilla {@link RecipeManager},
 * so the worktable, the codex page and JEI all read the very same recipe — there is no second registration path.
 * It is applied from {@code OnDatapackSyncEvent}, which NeoForge posts immediately before the client recipe
 * packet is assembled, both on join and on {@code /reload}.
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

        ShapedRecipePattern corePattern = new ShapedRecipePattern(3, 3, core, Optional.empty());
        ShapedRecipePattern outerPattern = new ShapedRecipePattern(4, 1, outer, Optional.empty());

        ItemStack result = new ItemStack(Registry.SOUL_ENCHANTER.get());
        return new RecipeHolder<>(RECIPE_ID, new WorktableRecipe(corePattern, outerPattern, result));
    }

    private static Ingredient ingredient(ModConfigSpec.ConfigValue<String> value) {
        Optional<Item> item = EcConfig.recipeItem(value);
        return item.map(i -> Ingredient.of(new ItemStack(i))).orElse(Ingredient.EMPTY);
    }

    /**
     * Swaps the Eidolon recipe for the configured one. Idempotent, so it can run on every datapack sync.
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

        List<RecipeHolder<?>> recipes = new ArrayList<>();
        for (RecipeHolder<?> existing : manager.getOrderedRecipes()) {
            if (!existing.id().equals(RECIPE_ID)) {
                recipes.add(existing);
            }
        }
        recipes.add(holder);
        manager.replaceRecipes(recipes);
    }
}