/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.api;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentMap;

import net.minecraft.resources.Identifier;

import xland.mcmod.neospeedzero.difficulty.BuiltinDifficulty;
import xland.mcmod.neospeedzero.difficulty.SpeedrunDifficulty;

import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;

import com.google.common.collect.Maps;

public final class SpeedrunDifficulties {
    private static final ConcurrentMap<Identifier, SpeedrunDifficulty> REGISTRY_MAP = Maps.newConcurrentMap();

    public static void register(SpeedrunDifficulty difficulty) {
        if (REGISTRY_MAP.putIfAbsent(difficulty.id(), difficulty) != null) {
            throw new IllegalStateException("Duplicate registry of " + difficulty.id());
        }
    }

    @Nullable
    public static SpeedrunDifficulty get(Identifier id) {
        return REGISTRY_MAP.get(id);
    }

    @ApiStatus.Internal
    public static void registerBuiltins() {
        for (BuiltinDifficulty difficulty : BuiltinDifficulty.values()) {
            register(difficulty);
        }
    }

    public static Set<Identifier> keys() {
        return Collections.unmodifiableSet(REGISTRY_MAP.keySet());
    }

    public static Set<Map.Entry<Identifier, SpeedrunDifficulty>> entries() {
        return Collections.unmodifiableSet(REGISTRY_MAP.entrySet());
    }
}
