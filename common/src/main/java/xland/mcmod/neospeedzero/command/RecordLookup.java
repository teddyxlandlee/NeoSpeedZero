/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.command;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import xland.mcmod.neospeedzero.NeoSpeedTranslations;
import xland.mcmod.neospeedzero.record.manager.RecordManager;

import com.mojang.datafixers.util.Either;

record RecordLookup(String prefix) implements RecordReference {
    @Override
    public Either<UUID, Component> parse(RecordManager manager) {
        List<UUID> uuids = manager.getAllRecordIds().stream()
                .filter(uuid -> toUndashedString(uuid).startsWith(prefix()))
                .toList();
        return switch (uuids.size()) {
            case 0 -> Either.right(NeoSpeedTranslations.RECORD_NOT_FOUND.createWithArgs(toString()));
            case 1 -> Either.left(uuids.getFirst());
            default -> Either.right(NeoSpeedTranslations.RECORD_LOOKUP_AMBIGUOUS.createWithArgs(toString()));
        };
    }

    @Override
    public String toString() {
        return "#" + prefix();
    }

    static RecordReference of(String s) {
        if (s.startsWith("#")) return lookup(s.substring(1));

        try {
            return new Definite(UUID.fromString(s));
        } catch (IllegalArgumentException e) {
            // not a definite reference
            return lookup(s);
        }
    }

    private static final Pattern LOOKUP_REGEX = Pattern.compile("^[0-9a-f]{4,32}$");

    private static RecordReference lookup(String s) {
        s = s.replace("-", "").toLowerCase(Locale.ROOT);

        if (!LOOKUP_REGEX.matcher(s).matches()) {
            return new Failure(NeoSpeedTranslations.RECORD_LOOKUP_INVALID_REFERENCE.createWithArgs('#' + s));
        }

        return new RecordLookup(s);
    }

    private static String toUndashedString(UUID uuid) {
        return String.format(Locale.ROOT, "%016x%016x", uuid.getMostSignificantBits(), uuid.getLeastSignificantBits());
    }

    static RecordReference ofPlayer(ServerPlayer targetPlayer) {
        return new PlayerBased(targetPlayer);
    }

    record Definite(UUID uuid) implements RecordReference {
        @Override
        public Either<UUID, Component> parse(RecordManager manager) {
            // do not check whether it exists, so far
            // this check will be handled by RecordManager, in case of "ghost holders"
            return Either.left(uuid());
        }
    }

    record Failure(Component message) implements RecordReference {
        @Override
        public Either<UUID, Component> parse(RecordManager manager) {
            return Either.right(message());
        }
    }

    record PlayerBased(ServerPlayer player) implements RecordReference {
        @Override
        public Either<UUID, Component> parse(RecordManager manager) {
            UUID uuid = manager.findRecordIdByPlayer(player());
            return uuid != null
                    ? Either.left(uuid)
                    : Either.right(NeoSpeedTranslations.PLAYER_NOT_SPEEDRUNNING.createWithArgs(player.getDisplayName()));
        }
    }
}
