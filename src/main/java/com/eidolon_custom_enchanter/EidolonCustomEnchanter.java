package com.eidolon_custom_enchanter;

import com.eidolon_custom_enchanter.config.ConfigValidator;
import com.eidolon_custom_enchanter.config.EcConfig;
import com.eidolon_custom_enchanter.recipe.SoulEnchanterRecipeInjector;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entry point of <em>Eidolon: Custom Soul Enchanter</em>.
 * <p>
 * A thin NeoForge add-on around the Eidolon Repraised Soul Enchanter. It replaces the soul shard cost with a
 * configurable one, derives the experience cost from the vanilla anvil cost, owns the two Eidolon Soul Enchanter
 * limits and rebuilds the Soul Enchanter worktable recipe from configuration. Everything else of the original
 * block — its candidates, enchantment rules, statistics, sound and save data — is left untouched.
 */
@Mod(EidolonCustomEnchanter.MOD_ID)
public final class EidolonCustomEnchanter {

    public static final String MOD_ID = "eidolon_custom_enchanter";
    public static final Logger LOGGER = LoggerFactory.getLogger("Eidolon Custom Soul Enchanter");

    public EidolonCustomEnchanter(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, EcConfig.SPEC);

        registerConfigScreen(container);

        modBus.addListener(this::onConfigLoad);

        NeoForge.EVENT_BUS.addListener(this::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
    }

    /**
     * Registers the in game configuration screen. The client only class is loaded lazily, so this is safe on a
     * dedicated server, where the extension point is never queried.
     *
     * @param container this mod's container, handed to the screen factory
     */
    private static void registerConfigScreen(ModContainer container) {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
        com.eidolon_custom_enchanter.client.ConfigScreenRegistration.register(container);
    }

    private void onConfigLoad(ModConfigEvent event) {
        if ((event instanceof ModConfigEvent.Loading || event instanceof ModConfigEvent.Reloading)
                && event.getConfig().getSpec() == EcConfig.SPEC) {
            ConfigValidator.validate();
        }
    }

    private void onDatapackSync(OnDatapackSyncEvent event) {
        // A single-player sync is a join: send the recipe already installed at startup or reload.
        if (event.getPlayer() == null) {
            SoulEnchanterRecipeInjector.inject(event.getPlayerList().getServer().getRecipeManager());
        }
    }

    private void onServerStarted(ServerStartedEvent event) {
        SoulEnchanterRecipeInjector.inject(event.getServer().getRecipeManager());
        if (!SoulEnchanterRecipeInjector.hasRecipe(event.getServer().getRecipeManager())) {
            LOGGER.error("The Soul Enchanter worktable recipe is missing after the initial reload.");
        }
    }
}