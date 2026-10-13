/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import xland.mcmod.neospeedzero.NeoSpeedZero;
import xland.mcmod.neospeedzero.NeoSpeedZeroClient;
import xland.mcmod.neospeedzero.neoforge.event.PlatformEventsNeoForge;

@Mod(NeoSpeedZero.MOD_ID)
public final class NeoSpeedZeroNeoForge {
    public NeoSpeedZeroNeoForge(IEventBus modBus, Dist dist) {
        // Run our common setup.
        NeoSpeedZero.init();
        modBus.addListener(FMLClientSetupEvent.class, NeoSpeedZeroNeoForge::onClientSetup);
        PlatformEventsNeoForge.GAME_RULE_REG.register(modBus);
        if (dist.isClient()) {
            NeoSpeedZeroClient.initLangPatch();
        }
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(NeoSpeedZeroClient::initClient);
    }
}
