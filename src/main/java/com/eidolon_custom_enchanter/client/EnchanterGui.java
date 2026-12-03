package com.eidolon_custom_enchanter.client;

import com.eidolon_custom_enchanter.config.EcConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Shared client side pieces of the Soul Enchanter GUI: the custom texture, the experience tier table and the
 * material placeholder rendering.
 */
public final class EnchanterGui {

    /** GUI texture of this mod, 256 by 256 with an alpha channel. */
    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("eidolon_custom_enchanter", "textures/gui/soul_enchanter.png");

    /**
     * Font of the experience numbers. It references the vanilla ASCII provider only, so the digits keep the same
     * glyphs and the same advance whether or not the player has forced the Unicode fallback font on.
     */
    public static final ResourceLocation EXPERIENCE_FONT =
            ResourceLocation.fromNamespaceAndPath("eidolon_custom_enchanter", "experience");

    /** Optical right anchor for a lone {@code 1}, whose glyph is narrow and sits left of its advance. */
    public static final int XP_NUMBER_RIGHT_ONE = 16;

    /** Optical right anchor for a single digit {@code 2} to {@code 9}. */
    public static final int XP_NUMBER_RIGHT_SINGLE = 15;

    /** Optical right anchor for two digit numbers, which the wider glyph body needs. */
    public static final int XP_NUMBER_RIGHT_MULTI = 19;

    /** Baseline offset of the number inside the 16 by 16 experience icon. */
    public static final int XP_NUMBER_TOP = 4;

    /** Number colour while the enchantment can be paid for. */
    public static final int XP_NUMBER_BRIGHT = 0xE6EDB4;

    /** One pixel outline around the bright number. */
    public static final int XP_NUMBER_BRIGHT_OUTLINE = 0x202900;

    /** Number colour while the enchantment cannot be paid for. */
    public static final int XP_NUMBER_DARK = 0x80645E;

    /** One pixel outline around the dark number. */
    public static final int XP_NUMBER_DARK_OUTLINE = 0x4B3530;

    // ---- UV regions of the texture ----
    public static final int BUTTON_NORMAL_U = 0, BUTTON_NORMAL_V = 166;
    public static final int BUTTON_DISABLED_U = 0, BUTTON_DISABLED_V = 185;
    public static final int BUTTON_HOVERED_U = 0, BUTTON_HOVERED_V = 204;
    public static final int BUTTON_WIDTH = 108, BUTTON_HEIGHT = 19;

    public static final int MATERIAL_BORDER_U = 176, MATERIAL_BORDER_V = 43;
    public static final int MATERIAL_BORDER_SIZE = 24;

    /** Texture U of the ten experience tiers, ordered from the cheapest tier to the most expensive. */
    public static final int[] XP_ICON_U = {160, 176, 192, 208, 224, 80, 96, 112, 128, 144};
    public static final int XP_ICON_BRIGHT_V = 223;
    public static final int XP_ICON_DARK_V = 239;
    public static final int XP_ICON_SIZE = 16;

    // ---- GUI relative positions ----
    public static final int MATERIAL_SLOT_X = 35, MATERIAL_SLOT_Y = 47;
    public static final int MATERIAL_BORDER_X = 31, MATERIAL_BORDER_Y = 43;
    public static final int XP_ICON_X = 61, XP_ICON_FIRST_Y = 15, XP_ICON_STEP = 19;

    private EnchanterGui() {
    }

    /**
     * Maps an experience cost to one of the ten icon tiers.
     *
     * @param experienceCost the levels the enchantment will consume
     * @return the tier, clamped into {@code 0..9}
     */
    public static int tier(int experienceCost) {
        int max = Math.max(1, EcConfig.INSTANCE.maxExperienceCost.get());
        int tier = (int) (((long) experienceCost * 10L - 1L) / (long) max);
        return Math.max(0, Math.min(9, tier));
    }

    /** @return the texture U of the icon for {@code experienceCost}. */
    public static int iconU(int experienceCost) {
        return XP_ICON_U[tier(experienceCost)];
    }

    /** @return the texture V of the icon, bright when the enchantment can be paid for. */
    public static int iconV(boolean enabled) {
        return enabled ? XP_ICON_BRIGHT_V : XP_ICON_DARK_V;
    }

    /** Draws the ornate copper frame that surrounds the material slot. */
    public static void drawMaterialBorder(GuiGraphics graphics, int left, int top) {
        graphics.blit(TEXTURE, left + MATERIAL_BORDER_X, top + MATERIAL_BORDER_Y,
                MATERIAL_BORDER_U, MATERIAL_BORDER_V,
                MATERIAL_BORDER_SIZE, MATERIAL_BORDER_SIZE, 256, 256);
    }

    /**
     * Draws the dimmed ghost of the configured material in the empty material slot.
     * <p>
     * The native item model is reused, so the placeholder always matches the item the server will charge for. A
     * grey shader tint makes it read as a hint rather than as an item that is really there; the tint is reset right
     * after the icon so no other GUI element is affected.
     */
    public static void drawMaterialPlaceholder(GuiGraphics graphics, int left, int top) {
        ItemStack placeholder = EcConfig.materialStack();
        if (placeholder.isEmpty()) {
            return;
        }
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(0.30F, 0.30F, 0.30F, 0.55F);
        graphics.renderFakeItem(placeholder, left + MATERIAL_SLOT_X, top + MATERIAL_SLOT_Y);
        graphics.flush();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /**
     * Picks the optical right anchor of the number by glyph shape.
     * <p>
     * A plain right aligned baseline would leave the narrow {@code 1} floating left of the icon centre and would
     * push two digit numbers against the icon rim, so each width class gets its own anchor, measured from the top
     * left corner of the 16 by 16 icon.
     *
     * @param text the number as it will be drawn
     * @return the x offset, relative to the icon, that the right edge of the text should land on
     */
    public static int opticalRight(String text) {
        if ("1".equals(text)) {
            return XP_NUMBER_RIGHT_ONE;
        }
        return text.length() == 1 ? XP_NUMBER_RIGHT_SINGLE : XP_NUMBER_RIGHT_MULTI;
    }

    /**
     * Draws the experience cost on top of its icon: optically right aligned, one pixel outline,
     * no vanilla drop shadow.
     * <p>
     * Width and drawing both use the same {@link Component} carrying the {@code experience} font style, so the
     * measurement always matches what is rendered - also when the player force enables the Unicode font, because
     * the referenced provider has no Unicode fallback and the font style overrides the option.
     *
     * @param graphics       the graphics of the current frame
     * @param cost           the experience levels the enchantment consumes
     * @param enabled        whether the enchantment can be paid for, which selects the bright or dark palette
     * @param iconX          left edge of the 16 by 16 experience icon
     * @param iconY          top edge of the 16 by 16 experience icon
     */
    public static void drawExperienceNumber(GuiGraphics graphics, int cost, boolean enabled, int iconX, int iconY) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;

        String text = Integer.toString(cost);
        Component number = Component.literal(text)
                .withStyle(style -> style.withFont(EXPERIENCE_FONT));

        int textX = iconX + opticalRight(text) - font.width(number);
        int textY = iconY + XP_NUMBER_TOP;
        int colour = enabled ? XP_NUMBER_BRIGHT : XP_NUMBER_DARK;
        int outline = enabled ? XP_NUMBER_BRIGHT_OUTLINE : XP_NUMBER_DARK_OUTLINE;

        // Eight way one pixel outline; the vanilla shadow stays off so only this outline shows.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                graphics.drawString(font, number, textX + dx, textY + dy, outline, false);
            }
        }
        graphics.drawString(font, number, textX, textY, colour, false);
    }
}