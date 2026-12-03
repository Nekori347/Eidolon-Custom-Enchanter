package com.eidolon_custom_enchanter.client;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client only shim that registers the configuration screen factory.
 * <p>
 * Kept separate so {@code EidolonCustomEnchanter} never touches a client only class on a dedicated server, where
 * {@link EcConfigScreenFactory} is not even loaded.
 */
public final class ConfigScreenRegistration {

    private ConfigScreenRegistration() {
    }

    public static void register(ModContainer container) {
        IConfigScreenFactory factory = new EcConfigScreenFactory();
        container.registerExtensionPoint(IConfigScreenFactory.class, factory);
    }
}
