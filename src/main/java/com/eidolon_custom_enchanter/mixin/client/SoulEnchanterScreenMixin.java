package com.eidolon_custom_enchanter.mixin.client;

import alexthw.eidolon_repraised.gui.SoulEnchanterContainer;
import alexthw.eidolon_repraised.gui.SoulEnchanterScreen;
import com.eidolon_custom_enchanter.client.EnchanterGui;
import com.eidolon_custom_enchanter.config.EcConfig;
import com.eidolon_custom_enchanter.cost.SoulEnchantCost;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentNames;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Rebuilds the Soul Enchanter screen on the new texture and on the shared cost calculation.
 * <p>
 * The layout, the book animation, the enchantment rune names and the click handling are unchanged; what changes is
 * the material slot (adaptive placeholder plus a separately drawn copper frame), the experience button (one of the
 * ten digitless tiers with the real cost printed on it) and the tooltip, which now names the material and the exact
 * experience cost and flags a shortage.
 */
@Mixin(SoulEnchanterScreen.class)
public abstract class SoulEnchanterScreenMixin {

    /** Rune pixels before the enchantment name wraps. */
    @Unique
    private static final int EC_RUNE_WIDTH = 86;

    /** Colour of the disabled option runes. */
    @Unique
    private static final int EC_DISABLED_TEXT = 0x685E4A;

    // -------------------------------------------------------------------------------------------
    // Background
    // -------------------------------------------------------------------------------------------

    /**
     * Replaces the background render with the mod texture. The texture keeps the exact same layout, but stores the
     * copper frame and the ten digitless experience icons in separate regions, so the slot can be drawn adaptively.
     */
    @Inject(method = "renderBg", at = @At("HEAD"), cancellable = true)
    private void ec$renderBackground(GuiGraphics graphics, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
        SoulEnchanterScreen self = (SoulEnchanterScreen) (Object) this;
        SoulEnchanterContainer menu = self.getMenu();
        int left = ec$left(self);
        int top = ec$top(self);

        graphics.blit(EnchanterGui.TEXTURE, left, top, 0, 0, ec$width(self), ec$height(self), 256, 256);
        ((SoulEnchanterScreenAccessor) this).ec$renderBook(graphics, left, top, partialTick);

        EnchantmentNames.getInstance().initSeed(menu.getXPSeed());
        boolean creative = Minecraft.getInstance().player.getAbilities().instabuild;
        ItemStack material = menu.getSlot(1).getItem();

        for (int option = 0; option < 3; option++) {
            ec$renderOption(graphics, menu, option, left, top, mouseX, mouseY, creative, material);
        }

        if (material.isEmpty()) {
            EnchanterGui.drawMaterialPlaceholder(graphics, left, top);
        }
        EnchanterGui.drawMaterialBorder(graphics, left, top);

        ci.cancel();
    }

    /** Draws one enchantment option exactly where the original does. */
    @Unique
    private void ec$renderOption(GuiGraphics graphics, SoulEnchanterContainer menu, int option, int left, int top,
                                 int mouseX, int mouseY, boolean creative, ItemStack material) {
        Minecraft minecraft = Minecraft.getInstance();
        int buttonX = left + 60;
        int textX = buttonX + 20;
        int y = top + 14 + 19 * option;
        int level = menu.worldClue[option];

        FormattedText name = EnchantmentNames.getInstance().getRandomName(minecraft.font, EC_RUNE_WIDTH);

        if (level < 1) {
            graphics.blit(EnchanterGui.TEXTURE, buttonX, y,
                    EnchanterGui.BUTTON_DISABLED_U, EnchanterGui.BUTTON_DISABLED_V,
                    EnchanterGui.BUTTON_WIDTH, EnchanterGui.BUTTON_HEIGHT, 256, 256);
            return;
        }

        SoulEnchantCost cost = ec$cost(menu, option);
        boolean affordable = creative || ec$canAfford(material, cost);

        if (!affordable || menu.enchantClue[option] == -1) {
            graphics.blit(EnchanterGui.TEXTURE, buttonX, y,
                    EnchanterGui.BUTTON_DISABLED_U, EnchanterGui.BUTTON_DISABLED_V,
                    EnchanterGui.BUTTON_WIDTH, EnchanterGui.BUTTON_HEIGHT, 256, 256);
            ec$drawExperienceIcon(graphics, cost.experienceCost(), false, left, top, option);
            graphics.drawWordWrap(minecraft.font, name, textX, y + 2, EC_RUNE_WIDTH,
                    (EC_DISABLED_TEXT & 0xFEFEFE) >> 1);
            return;
        }

        int relativeX = mouseX - buttonX;
        int relativeY = mouseY - y;
        boolean hovered = relativeX >= 0 && relativeY >= 0 && relativeX < 108 && relativeY < EnchanterGui.BUTTON_HEIGHT;

        graphics.blit(EnchanterGui.TEXTURE, buttonX, y,
                hovered ? EnchanterGui.BUTTON_HOVERED_U : EnchanterGui.BUTTON_NORMAL_U,
                hovered ? EnchanterGui.BUTTON_HOVERED_V : EnchanterGui.BUTTON_NORMAL_V,
                EnchanterGui.BUTTON_WIDTH, EnchanterGui.BUTTON_HEIGHT, 256, 256);

        ec$drawExperienceIcon(graphics, cost.experienceCost(), true, left, top, option);
        graphics.drawWordWrap(minecraft.font, name, textX, y + 2, EC_RUNE_WIDTH, hovered ? 0xFFFF80 : 0x80FF20);
    }

    /** Draws the experience tier icon and the real cost on top of it. */
    @Unique
    private void ec$drawExperienceIcon(GuiGraphics graphics, int experienceCost, boolean enabled, int left, int top, int option) {
        int iconX = left + EnchanterGui.XP_ICON_X;
        int iconY = top + EnchanterGui.XP_ICON_FIRST_Y + EnchanterGui.XP_ICON_STEP * option;

        graphics.blit(EnchanterGui.TEXTURE, iconX, iconY, EnchanterGui.iconU(experienceCost),
                EnchanterGui.iconV(enabled), EnchanterGui.XP_ICON_SIZE, EnchanterGui.XP_ICON_SIZE, 256, 256);

        EnchanterGui.drawExperienceNumber(graphics, experienceCost, enabled, iconX, iconY);
    }

    // -------------------------------------------------------------------------------------------
    // Tooltip
    // -------------------------------------------------------------------------------------------

    /** Replaces the vanilla tooltip list with one that describes the configured cost. */
    @Redirect(
            method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderComponentTooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;II)V")
    )
    private void ec$renderTooltip(GuiGraphics graphics, net.minecraft.client.gui.Font font, List<Component> original,
                                  int mouseX, int mouseY) {
        SoulEnchanterScreen self = (SoulEnchanterScreen) (Object) this;
        int option = ec$hoveredOption(self, mouseX, mouseY);
        if (option < 0) {
            graphics.renderComponentTooltip(font, original, mouseX, mouseY);
            return;
        }
        graphics.renderComponentTooltip(font, ec$buildTooltip(self.getMenu(), option), mouseX, mouseY);
    }

    /** @return the option index the cursor is over, or {@code -1}. */
    @Unique
    private static int ec$hoveredOption(SoulEnchanterScreen screen, int mouseX, int mouseY) {
        for (int option = 0; option < 3; option++) {
            int x = mouseX - (ec$left(screen) + 60);
            int y = mouseY - (ec$top(screen) + 14 + 19 * option);
            if (x >= 0 && y >= 0 && x < 108 && y < 17 && screen.getMenu().worldClue[option] > 0) {
                return option;
            }
        }
        return -1;
    }

    /** Builds the hover lines: name, target level, material, experience and the reason it is unavailable. */
    @Unique
    private static List<Component> ec$buildTooltip(SoulEnchanterContainer menu, int option) {
        List<Component> lines = new ArrayList<>();
        Minecraft minecraft = Minecraft.getInstance();
        int level = menu.worldClue[option];
        Optional<Holder.Reference<Enchantment>> enchantment = minecraft.level.registryAccess()
                .registryOrThrow(Registries.ENCHANTMENT).getHolder(menu.enchantClue[option]);

        lines.add(Component.translatable("container.enchant.clue",
                        enchantment.isEmpty() ? CommonComponents.EMPTY
                                : Enchantment.getFullname(enchantment.get(), level))
                .withStyle(ChatFormatting.WHITE));

        if (enchantment.isEmpty()) {
            lines.add(CommonComponents.EMPTY);
            lines.add(Component.translatable("neoforge.container.enchant.limitedEnchantability")
                    .withStyle(ChatFormatting.RED));
            return lines;
        }

        if (minecraft.player.getAbilities().instabuild) {
            return lines;
        }

        SoulEnchantCost cost = ec$cost(menu, option);
        ItemStack material = menu.getSlot(1).getItem();
        ItemStack required = EcConfig.materialStack();
        int haveMaterial = SoulEnchantCost.materialCount(material);
        int haveExperience = minecraft.player.experienceLevel;

        lines.add(CommonComponents.EMPTY);

        if (required.isEmpty()) {
            lines.add(Component.translatable("tooltip.eidolon_custom_enchanter.error.material_missing")
                    .withStyle(ChatFormatting.RED));
        } else {
            MutableComponent materialLine = Component.translatable("tooltip.eidolon_custom_enchanter.material",
                    required.getHoverName(), cost.materialCost());
            lines.add(materialLine.withStyle(haveMaterial >= cost.materialCost()
                    ? ChatFormatting.GRAY : ChatFormatting.RED));
        }

        MutableComponent experienceLine = cost.experienceCost() == 1
                ? Component.translatable("container.enchant.level.one")
                : Component.translatable("container.enchant.level.many", cost.experienceCost());
        lines.add(experienceLine.withStyle(haveExperience >= cost.experienceCost()
                ? ChatFormatting.GRAY : ChatFormatting.RED));

        if (haveMaterial < cost.materialCost()) {
            lines.add(Component.translatable("tooltip.eidolon_custom_enchanter.not_enough_material")
                    .withStyle(ChatFormatting.RED));
        }
        if (haveExperience < cost.experienceCost()) {
            lines.add(Component.translatable("tooltip.eidolon_custom_enchanter.not_enough_experience")
                    .withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    // -------------------------------------------------------------------------------------------
    // Cost
    // -------------------------------------------------------------------------------------------

    /** @return the cost of an option, computed with the same helper the server uses. */
    @Unique
    private static SoulEnchantCost ec$cost(SoulEnchanterContainer menu, int option) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || option < 0 || option > 2) {
            return SoulEnchantCost.FREE;
        }
        int clueId = menu.enchantClue[option];
        int level = menu.worldClue[option];
        if (clueId < 0 || level <= 0) {
            return SoulEnchantCost.FREE;
        }
        Optional<Holder.Reference<Enchantment>> enchantment =
                minecraft.level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(clueId);
        return enchantment.map(holder -> SoulEnchantCost.of(menu.getSlot(0).getItem(), holder, level,
                        minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)))
                .orElse(SoulEnchantCost.FREE);
    }

    @Unique
    private static boolean ec$canAfford(ItemStack material, SoulEnchantCost cost) {
        Minecraft minecraft = Minecraft.getInstance();
        return SoulEnchantCost.materialCount(material) >= cost.materialCost()
                && minecraft.player.experienceLevel >= cost.experienceCost();
    }

    // -------------------------------------------------------------------------------------------
    // Geometry (the vanilla fields are protected)
    // -------------------------------------------------------------------------------------------

    @Unique
    private static int ec$left(SoulEnchanterScreen screen) {
        return (screen.width - ((AbstractContainerScreenAccessor) screen).ec$imageWidth()) / 2;
    }

    @Unique
    private static int ec$top(SoulEnchanterScreen screen) {
        return (screen.height - ((AbstractContainerScreenAccessor) screen).ec$imageHeight()) / 2;
    }

    @Unique
    private static int ec$width(SoulEnchanterScreen screen) {
        return ((AbstractContainerScreenAccessor) screen).ec$imageWidth();
    }

    @Unique
    private static int ec$height(SoulEnchanterScreen screen) {
        return ((AbstractContainerScreenAccessor) screen).ec$imageHeight();
    }
}