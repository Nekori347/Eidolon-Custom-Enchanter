package com.eidolon_custom_enchanter.config;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Optional;

/**
 * Server side configuration of the mod.
 * <p>
 * Everything the Soul Enchanter costs, the limits it applies and the recipe it is built from live in this single
 * file ({@code config/eidolon_custom_enchanter-server.toml}), so a pack author can rebalance the whole feature
 * without touching the Eidolon config.
 * <p>
 * Every comment is written twice, Chinese first and English second, because the generated TOML is read by players of
 * both languages and the file itself cannot be localised. The in game screen does not use these comments: it reads
 * the {@code *.configuration.*} translation keys from the language files instead.
 */
public final class EcConfig {

    public static final ModConfigSpec SPEC;
    public static final EcConfig INSTANCE;

    // [material]
    public final ModConfigSpec.ConfigValue<String> materialItem;
    public final ModConfigSpec.IntValue tier1Cost;
    public final ModConfigSpec.IntValue tier2Cost;
    public final ModConfigSpec.IntValue tier3Cost;
    public final ModConfigSpec.IntValue tier4Cost;
    public final ModConfigSpec.IntValue costPerLevel;
    public final ModConfigSpec.IntValue maxMaterialCost;

    // [experience]
    public final ModConfigSpec.DoubleValue experienceMultiplier;
    public final ModConfigSpec.IntValue experiencePerExistingEnchantment;
    public final ModConfigSpec.IntValue maxExperienceCost;

    // [limits]
    public final ModConfigSpec.IntValue maxUses;
    public final ModConfigSpec.IntValue maxEnchantments;

    // [recipe]
    public final ModConfigSpec.ConfigValue<String> topLeft;
    public final ModConfigSpec.ConfigValue<String> topCenter;
    public final ModConfigSpec.ConfigValue<String> topRight;
    public final ModConfigSpec.ConfigValue<String> middleLeft;
    public final ModConfigSpec.ConfigValue<String> middleCenter;
    public final ModConfigSpec.ConfigValue<String> middleRight;
    public final ModConfigSpec.ConfigValue<String> bottomLeft;
    public final ModConfigSpec.ConfigValue<String> bottomCenter;
    public final ModConfigSpec.ConfigValue<String> bottomRight;
    public final ModConfigSpec.ConfigValue<String> outerTop;
    public final ModConfigSpec.ConfigValue<String> outerRight;
    public final ModConfigSpec.ConfigValue<String> outerBottom;
    public final ModConfigSpec.ConfigValue<String> outerLeft;

    private EcConfig(ModConfigSpec.Builder builder) {
        builder.comment(
                "材料 / Material",
                "灵歌附魔台每次附魔所消耗的材料物品。",
                "The item consumed by the Soul Enchanter on every enchantment.",
                "修改后需要重新进入世界或重启服务端生效。",
                "Changes take effect after re-entering the world or restarting the server.")
                .translation("eidolon_custom_enchanter.configuration.section.material")
                .push("material");

        materialItem = builder
                .comment(
                        "每次附魔消耗的物品 ID。默认使用小型灵魂宝石。",
                        "Item id consumed on every enchantment. Defaults to the lesser soul gem.",
                        "留空或填写不存在的物品会导致校验失败并回退到默认值。",
                        "An empty or unknown id fails validation and falls back to the default.")
                .translation("eidolon_custom_enchanter.configuration.material.item")
                .define("item", "eidolon_repraised:lesser_soul_gem", EcConfig::isValidItemId);

        builder.comment(
                "材料档位 / Material tiers",
                "按附魔的铁砧成本系数（Enchantment#getAnvilCost）分档，决定基础材料消耗。",
                "Material tiers keyed on the vanilla anvil cost of the enchantment (Enchantment#getAnvilCost).",
                "材料消耗 = min(maxCost, 档位基础值 + (目标等级 - 1) × costPerLevel)。",
                "Material cost = min(maxCost, tier base + (target level - 1) * costPerLevel).");

        tier1Cost = builder
                .comment(
                        "铁砧成本系数 ≤ 1 的基础材料消耗。",
                        "Base material for anvil cost <= 1.")
                .translation("eidolon_custom_enchanter.configuration.material.tier1cost")
                .defineInRange("tier1Cost", 2, 1, 64);
        tier2Cost = builder
                .comment(
                        "铁砧成本系数 = 2 的基础材料消耗。",
                        "Base material for anvil cost == 2.")
                .translation("eidolon_custom_enchanter.configuration.material.tier2cost")
                .defineInRange("tier2Cost", 4, 1, 64);
        tier3Cost = builder
                .comment(
                        "铁砧成本系数 = 3 或 4 的基础材料消耗。",
                        "Base material for anvil cost 3 and 4.")
                .translation("eidolon_custom_enchanter.configuration.material.tier3cost")
                .defineInRange("tier3Cost", 6, 1, 64);
        tier4Cost = builder
                .comment(
                        "铁砧成本系数 ≥ 5 的基础材料消耗。",
                        "Base material for anvil cost >= 5.")
                .translation("eidolon_custom_enchanter.configuration.material.tier4cost")
                .defineInRange("tier4Cost", 10, 1, 64);

        costPerLevel = builder
                .comment(
                        "目标等级每提高一级追加的材料数量。填 0 表示材料不随等级增长。",
                        "Extra material for every target level above the first. 0 disables the level scaling.")
                .translation("eidolon_custom_enchanter.configuration.material.costperlevel")
                .defineInRange("costPerLevel", 1, 0, 64);
        maxMaterialCost = builder
                .comment(
                        "单次附魔的材料消耗上限，超过该值的部分会被裁掉。",
                        "Upper bound of the material cost of a single enchantment; anything above is clamped.",
                        "不能超过材料物品单槽的堆叠上限。",
                        "Must not exceed the stack size of the material item.")
                .translation("eidolon_custom_enchanter.configuration.material.maxcost")
                .defineInRange("maxCost", 10, 1, 64);
        builder.pop();

        builder.comment(
                "经验 / Experience",
                "灵歌附魔台消耗的是玩家的经验等级，不是经验点。",
                "The Soul Enchanter consumes player experience levels, not experience points.",
                "经验费用 = clamp(ceil(铁砧成本 × 目标等级 × costMultiplier) + 已有附魔种数 × costPerExistingEnchantment, 1, maxCost)。",
                "Experience cost = clamp(ceil(anvil cost * target level * costMultiplier) + existing enchantment count * costPerExistingEnchantment, 1, maxCost).")
                .translation("eidolon_custom_enchanter.configuration.section.experience")
                .push("experience");
        experienceMultiplier = builder
                .comment(
                        "铁砧成本系数 × 目标等级 的倍率，决定经验费用的主体部分。",
                        "Multiplier applied to (anvil cost * target level); it makes up the bulk of the experience cost.")
                .translation("eidolon_custom_enchanter.configuration.experience.costmultiplier")
                .defineInRange("costMultiplier", 2.0D, 0.0D, 10000.0D);
        experiencePerExistingEnchantment = builder
                .comment(
                        "物品上每有 1 种已有附魔，追加的经验等级。附魔前统计。",
                        "Extra experience levels for every enchantment the item already carries, counted before the enchantment is applied.")
                .translation("eidolon_custom_enchanter.configuration.experience.costperexistingenchantment")
                .defineInRange("costPerExistingEnchantment", 2, 0, 10000);
        maxExperienceCost = builder
                .comment(
                        "单次附魔的经验等级上限，实际扣除的等级不会超过该值。",
                        "Upper bound of the experience levels removed by a single enchantment.")
                .translation("eidolon_custom_enchanter.configuration.experience.maxcost")
                .defineInRange("maxCost", 30, 1, 21863);
        builder.pop();

        builder.comment(
                "限制 / Limits",
                "接管幻梦原本的两项灵歌附魔台限制，以本文件为准。",
                "These two Soul Enchanter limits are taken over from the Eidolon config; this file wins.",
                "两项都填 -1 表示无限制。",
                "-1 means unlimited for both entries.")
                .translation("eidolon_custom_enchanter.configuration.section.limits")
                .push("limits");
        maxUses = builder
                .comment(
                        "同一件物品最多可以被灵歌附魔台附魔几次。负数表示无限制。",
                        "How often the Soul Enchanter may enchant the same item. A negative value means unlimited.")
                .translation("eidolon_custom_enchanter.configuration.limits.soulenchantermaximumuses")
                .defineInRange("soulEnchanterMaximumUses", -1, Integer.MIN_VALUE, Integer.MAX_VALUE);
        maxEnchantments = builder
                .comment(
                        "物品最多可以带有多少种已有附魔才仍被接受。负数表示无限制。",
                        "How many enchantments an item may already carry and still be accepted. A negative value means unlimited.")
                .translation("eidolon_custom_enchanter.configuration.limits.soulenchantermaximumenchantments")
                .defineInRange("soulEnchanterMaximumEnchantments", -1, Integer.MIN_VALUE, Integer.MAX_VALUE);
        builder.pop();

        builder.comment(
                "配方 / Recipe",
                "灵歌附魔台在幻梦奥术工作台上的合成配方，按槽位分别填写物品 ID。",
                "Recipe of the Soul Enchanter on the Eidolon arcane worktable, one item id per slot.",
                "核心为 3×3 九格；外围为工作台四周的四格，固定顺序 上 / 右 / 下 / 左。",
                "The core is the 3x3 grid; the outer ring is the four slots around it, in the fixed order top, right, bottom, left.",
                "任意槽位填空字符串表示该格不要求物品。",
                "An empty string means the slot is not required.",
                "核心和外围各至少填写一个材料。核心四周的空白行列按原版有序配方处理，外围槽位不移动。",
                "Use at least one ingredient in both the core and outer ring. Empty rows and columns at the edges of the core are trimmed like a vanilla shaped recipe. Outer slots stay fixed.",
                "配方无效时保留数据包加载的配方，并在日志中报错。",
                "If the recipe is invalid, the datapack recipe is kept and an error is logged.")
                .translation("eidolon_custom_enchanter.configuration.section.recipe")
                .push("recipe");

        builder.comment("核心：左上。", "Core: top left.");
        topLeft = itemEntry(builder, "topleft", "topLeft", "eidolon_repraised:magic_ink");
        builder.comment("核心：中上。", "Core: top center.");
        topCenter = itemEntry(builder, "topcenter", "topCenter", "eidolon_repraised:codex");
        builder.comment("核心：右上。", "Core: top right.");
        topRight = itemEntry(builder, "topright", "topRight", "eidolon_repraised:magic_ink");
        builder.comment("核心：左中。", "Core: middle left.");
        middleLeft = itemEntry(builder, "middleleft", "middleLeft", "eidolon_repraised:gold_inlay");
        builder.comment("核心：正中。", "Core: middle center.");
        middleCenter = itemEntry(builder, "middlecenter", "middleCenter", "minecraft:enchanting_table");
        builder.comment("核心：右中。", "Core: middle right.");
        middleRight = itemEntry(builder, "middleright", "middleRight", "eidolon_repraised:gold_inlay");
        builder.comment("核心：左下。", "Core: bottom left.");
        bottomLeft = itemEntry(builder, "bottomleft", "bottomLeft", "minecraft:obsidian");
        builder.comment("核心：中下。", "Core: bottom center.");
        bottomCenter = itemEntry(builder, "bottomcenter", "bottomCenter", "minecraft:crying_obsidian");
        builder.comment("核心：右下。", "Core: bottom right.");
        bottomRight = itemEntry(builder, "bottomright", "bottomRight", "minecraft:obsidian");

        builder.comment(
                "外围：上。四格按 上 / 右 / 下 / 左 固定顺序构造，留空不会让其它材料错位。",
                "Outer ring: top. The four slots keep the fixed order top, right, bottom, left, so an empty slot never shifts the others.");
        outerTop = itemEntry(builder, "outertop", "outerTop", "eidolon_repraised:prestigious_palm");
        builder.comment("外围：右。", "Outer ring: right.");
        outerRight = itemEntry(builder, "outerright", "outerRight", "eidolon_repraised:resolute_belt");
        builder.comment("外围：下。", "Outer ring: bottom.");
        outerBottom = itemEntry(builder, "outerbottom", "outerBottom", "minecraft:netherite_ingot");
        builder.comment("外围：左。", "Outer ring: left.");
        outerLeft = itemEntry(builder, "outerleft", "outerLeft", "eidolon_repraised:resolute_belt");

        builder.pop();
    }

    private static ModConfigSpec.ConfigValue<String> itemEntry(ModConfigSpec.Builder builder, String translationPath,
                                                               String path, String defaultValue) {
        return builder
                .comment(
                        "物品 ID；填空字符串表示该格不要求物品。",
                        "Item id, or an empty string when the slot is not required.")
                .translation("eidolon_custom_enchanter.configuration.recipe." + translationPath)
                .define(path, defaultValue, EcConfig::isValidOptionalItemId);
    }

    /** @return whether {@code value} names an item that exists and is not air. */
    private static boolean isValidItemId(Object value) {
        if (!(value instanceof String text)) {
            return false;
        }
        return resolveItem(text).isPresent();
    }

    private static boolean isValidOptionalItemId(Object value) {
        if (!(value instanceof String text)) {
            return false;
        }
        return text.isEmpty() || resolveItem(text).isPresent();
    }

    private static Optional<Item> resolveItem(String text) {
        ResourceLocation id = ResourceLocation.tryParse(text);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return Optional.empty();
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == Items.AIR ? Optional.empty() : Optional.of(item);
    }

    static {
        final Pair<EcConfig, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(EcConfig::new);
        SPEC = pair.getRight();
        INSTANCE = pair.getLeft();
    }

    /** @return the configured material item, or {@code null} when the configured id does not exist. */
    public static Item materialItem() {
        return resolveItem(INSTANCE.materialItem.get()).orElse(null);
    }

    /** @return a fresh stack of the configured material, empty when the id does not resolve. */
    public static ItemStack materialStack() {
        Item item = materialItem();
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** @return the item of one recipe slot, empty when the slot must stay empty. */
    public static Optional<Item> recipeItem(ModConfigSpec.ConfigValue<String> value) {
        String text = value.get();
        return text.isEmpty() ? Optional.empty() : resolveItem(text);
    }

    /** @return the base material cost of an anvil cost tier. */
    public static int materialTierCost(int anvilCost) {
        EcConfig cfg = INSTANCE;
        if (anvilCost <= 1) {
            return cfg.tier1Cost.get();
        }
        if (anvilCost == 2) {
            return cfg.tier2Cost.get();
        }
        if (anvilCost <= 4) {
            return cfg.tier3Cost.get();
        }
        return cfg.tier4Cost.get();
    }
}