package com.eidolon_custom_enchanter.client;

import alexthw.eidolon_repraised.gui.SoulEnchanterScreen;
import com.eidolon_custom_enchanter.EidolonCustomEnchanter;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.Arrays;

/**
 * Development time client self check.
 * <p>
 * Touching the screen class is enough to run every client mixin on it; if one of them failed to apply the class load
 * throws and the failure is reported here, instead of showing up as a crash the first time a player opens the Soul
 * Enchanter.
 */
@EventBusSubscriber(modid = EidolonCustomEnchanter.MOD_ID, value = Dist.CLIENT)
public final class ClientSelfCheck {

    private ClientSelfCheck() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (!Boolean.getBoolean("eidolon_custom_enchanter.selfcheck")) {
            return;
        }
        try {
            Class<?> screen = Class.forName(SoulEnchanterScreen.class.getName());
            boolean screenMixin = Arrays.stream(screen.getDeclaredMethods())
                    .map(java.lang.reflect.Method::getName)
                    .anyMatch(name -> name.startsWith("ec$"));
            boolean accessor = Arrays.stream(screen.getInterfaces())
                    .anyMatch(iface -> iface.getName().endsWith("SoulEnchanterScreenAccessor"));
            EidolonCustomEnchanter.LOGGER.info("[SELFCHECK] client mixins applied: screenMixin={} accessor={}",
                    screenMixin, accessor);
        } catch (Throwable throwable) {
            EidolonCustomEnchanter.LOGGER.error("[SELFCHECK] client mixin failed to apply", throwable);
        }
    }
}
