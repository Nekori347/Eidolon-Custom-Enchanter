package com.eidolon_custom_enchanter.client;

import net.minecraft.client.gui.screens.Screen;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.jetbrains.annotations.NotNull;

/**
 * Hands NeoForge's own configuration screen to every mod list that asks for one.
 * <p>
 * Registering this single extension point is the whole integration: the Mods list of NeoForge, Configured and
 * Catalogue all query {@link IConfigScreenFactory} through {@link IConfigScreenFactory#getForMod}, so no support code
 * for any individual mod is needed and none of them becomes a dependency.
 */
public final class EcConfigScreenFactory implements IConfigScreenFactory {

    @Override
    public Screen createScreen(@NotNull ModContainer container, @NotNull Screen parent) {
        return new net.neoforged.neoforge.client.gui.ConfigurationScreen(container, parent);
    }
}
