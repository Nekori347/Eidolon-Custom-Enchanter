package com.eidolon_custom_enchanter.mixin.client;

import alexthw.eidolon_repraised.gui.SoulEnchanterScreen;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes the private book renderer so the replacement background can keep drawing the book. */
@Mixin(SoulEnchanterScreen.class)
public interface SoulEnchanterScreenAccessor {

    @Invoker("renderBook")
    void ec$renderBook(GuiGraphics graphics, int x, int y, float partialTick);
}
