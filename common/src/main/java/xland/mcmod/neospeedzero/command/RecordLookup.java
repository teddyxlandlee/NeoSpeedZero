/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.command;

import java.util.*;
import java.util.regex.Pattern;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import xland.mcmod.neospeedzero.NeoSpeedTranslations;
import xland.mcmod.neospeedzero.record.manager.RecordManager;

import org.jspecify.annotations.Nullable;

import com.mojang.datafixers.util.Either;

record RecordLookup(String prefix) implements RecordReference {
    static final Pattern LOOKUP_REGEX = Pattern.compile("^[0-9a-f]{4,32}$");

    @Override
    public Either<UUID, Component> parse(RecordManager manager) {
        List<? extends UUID> uuids = candidates(manager);
        return switch (uuids.size()) {
            case 0 -> Either.right(NeoSpeedTranslations.RECORD_NOT_FOUND.createWithArgs(toString()));
            case 1 -> Either.left(uuids.getFirst());
            default -> Either.right(NeoSpeedTranslations.RECORD_LOOKUP_AMBIGUOUS.createWithArgs(toString()));
        };
    }

    @Override
    public List<? extends UUID> candidates(RecordManager manager) {
        return manager.getAllRecordIds().stream()
                .filter(this::matches)
                .toList();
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

    private static RecordReference lookup(String s) {
        s = s.replace("-", "").toLowerCase(Locale.ROOT);

        if (!LOOKUP_REGEX.matcher(s).matches()) {
            return new Failure(NeoSpeedTranslations.RECORD_LOOKUP_INVALID_REFERENCE.createWithArgs('#' + s));
        }

        return new RecordLookup(s);
    }

    private boolean matches(UUID uuid) {
        final String prefix = prefix();
        // 01234567-89ab-cdef-8765-43210fedcba9
        // msb: 0123_4567_89ab_cdef; lsb: 8765_4321_0fed_cba9
        final String msbToString = HexFormat.of().toHexDigits(uuid.getMostSignificantBits());
        if (prefix.length() <= 16) {    // 0123
            return msbToString.startsWith(prefix);
        } else {    // 01234567_89ab_cdef_8765
            if (!prefix.startsWith(msbToString)) return false;
            final String lsbToString = HexFormat.of().toHexDigits(uuid.getLeastSignificantBits());
            return lsbToString.regionMatches(0, prefix, 16, prefix.length() - 16);
        }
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

        @Override
        public Iterable<? extends UUID> candidates(RecordManager manager) {
            return Collections.singleton(uuid());
        }
    }

    record Failure(Component message) implements RecordReference {
        @Override
        public Either<UUID, Component> parse(RecordManager manager) {
            return Either.right(message());
        }

        @Override
        public Iterable<? extends UUID> candidates(RecordManager manager) {
            return Collections.emptySet();
        }
    }

    record PlayerBased(ServerPlayer player) implements RecordReference {
        @Override
        public Either<UUID, Component> parse(RecordManager manager) {
            UUID uuid = find(manager);
            return uuid != null
                    ? Either.left(uuid)
                    : Either.right(NeoSpeedTranslations.PLAYER_NOT_SPEEDRUNNING.createWithArgs(player.getDisplayName()));
        }

        @Override
        public Iterable<? extends UUID> candidates(RecordManager manager) {
            UUID uuid = find(manager);
            return uuid != null ? Collections.singleton(uuid) : Collections.emptySet();
        }

        private @Nullable UUID find(RecordManager manager) {
            return manager.findRecordIdByPlayer(player());
        }
    }
}
