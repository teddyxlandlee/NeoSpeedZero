/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.record.manager;

import net.minecraft.server.MinecraftServer;

import xland.mcmod.neospeedzero.util.access.PlatformAccess;

import org.jetbrains.annotations.ApiStatus;

@ApiStatus.NonExtendable
public interface NeoSpeedServer {
    RecordManager ns0$recordManager();

    static RecordManager getRecordManager(MinecraftServer server) {
        return PlatformAccess.wrap(server).ns0$recordManager();
    }
}
