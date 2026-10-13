/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.record.manager;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import xland.mcmod.neospeedzero.record.SpeedrunRecord;

import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

@ApiStatus.NonExtendable
public interface NeoSpeedPlayer {
    static @Nullable SpeedrunRecord getCurrentRecord(ServerPlayer player) {
        SpeedrunRecordHolder holder = getServerRecordManager(player).findRecordByPlayer(player);
        return holder == null ? null : holder.record();
    }

    static RecordManager getServerRecordManager(ServerPlayer player) {
        return NeoSpeedServer.getRecordManager(getServer(player));
    }

    static long getTime(ServerPlayer player) {
        //noinspection resource
        return getServer(player).overworld().getGameTime();
    }

    @SuppressWarnings("resource")
    static MinecraftServer getServer(ServerPlayer player) {
        return player.level().getServer();
    }
}
