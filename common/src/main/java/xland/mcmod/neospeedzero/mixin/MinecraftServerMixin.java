/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.mixin;

import net.minecraft.server.MinecraftServer;

import xland.mcmod.neospeedzero.record.manager.NeoSpeedServer;
import xland.mcmod.neospeedzero.record.manager.RecordManager;

import org.jspecify.annotations.NonNull;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin implements NeoSpeedServer {
    @Unique
    private final RecordManager ns0$recordManager = new RecordManager((MinecraftServer) (Object) this);

    @Override
    public @NonNull RecordManager ns0$recordManager() {
        return ns0$recordManager;
    }
}
