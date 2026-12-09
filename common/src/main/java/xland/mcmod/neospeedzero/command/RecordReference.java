/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.command;

import java.util.UUID;
import java.util.function.Consumer;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import xland.mcmod.neospeedzero.record.manager.RecordManager;

import com.mojang.datafixers.util.Either;

public sealed interface RecordReference permits
        RecordLookup, RecordLookup.Definite, RecordLookup.Failure, RecordLookup.PlayerBased {
    Either<UUID, Component> parse(RecordManager manager);

    Iterable<? extends UUID> candidates(RecordManager manager);

    static RecordReference of(String s) {
        return RecordLookup.of(s);
    }

    static void suggest(RecordManager manager, String remaining, Consumer<? super String> builder) {
        of(remaining).candidates(manager).forEach(uuid -> builder.accept(uuid.toString()));
    }

    static RecordReference ofPlayer(ServerPlayer targetPlayer) {
        return RecordLookup.ofPlayer(targetPlayer);
    }
}
