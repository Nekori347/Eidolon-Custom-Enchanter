package com.eidolon_custom_enchanter.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads the protected geometry fields of the container screen. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {

    @Accessor("imageWidth")
    int ec$imageWidth();

    @Accessor("imageHeight")
    int ec$imageHeight();
}
