/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.difficulty;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import xland.mcmod.neospeedzero.api.SpeedrunDifficulties;
import xland.mcmod.neospeedzero.record.SpeedrunRecord;

import org.jetbrains.annotations.ApiStatus;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

public interface SpeedrunDifficulty {
    Codec<SpeedrunDifficulty> CODEC = Codec.lazyInitialized(() -> Identifier.CODEC.flatXmap(
            id -> Optional.ofNullable(SpeedrunDifficulties.get(id))
                    .map(DataResult::success)
                    .orElseGet(() -> DataResult.error(() -> "SpeedrunDifficulty not found: " + id)),
            speedrunDifficulty -> {
                //noinspection ConstantConditions: robustness
                if (speedrunDifficulty == null) return DataResult.error(() -> "null difficulty, should not happen");
                return DataResult.success(speedrunDifficulty.id());
            }
    ));

    Identifier id();

    default Component displayedName() {
        return Component.literal(id().toString());
    }

    /**
     * The display name that can be hovered in the goal-starting dialog.
     * @since 6.0.1
     */
    @ApiStatus.Experimental
    default Component displayedNameHoverable() {
        return this.displayedName();
    }

    void onStart(ServerPlayer player, SpeedrunRecord record);

    static SpeedrunDifficulty getDefault() {
        // Classic
        return BuiltinDifficulty.UU;
    }
}
