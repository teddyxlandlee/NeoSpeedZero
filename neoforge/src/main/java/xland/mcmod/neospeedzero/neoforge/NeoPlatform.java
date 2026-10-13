/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.neoforge;

import net.neoforged.fml.ModList;

import xland.mcmod.neospeedzero.neoforge.event.PlatformEventsNeoForge;
import xland.mcmod.neospeedzero.neoforge.network.PlatformNetworkNeoForge;
import xland.mcmod.neospeedzero.util.PlatformAPI;
import xland.mcmod.neospeedzero.util.event.PlatformEvents;
import xland.mcmod.neospeedzero.util.network.PlatformNetwork;

@PlatformAPI.Implementation(PlatformAPI.Platform.NEO)
public final class NeoPlatform extends PlatformAPI {
    @Override
    public boolean isLangPatchAvailable() {
        return ModList.get().isLoaded("enchlevellangpatch");
    }

    @Override
    public PlatformEvents events() {
        return PlatformEventsNeoForge.getInstance();
    }

    @Override
    public PlatformNetwork network() {
        return PlatformNetworkNeoForge.getInstance();
    }
}
