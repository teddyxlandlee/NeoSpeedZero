/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.record.manager;

import xland.mcmod.neospeedzero.record.SpeedrunRecord;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record SpeedrunRecordHolder(SpeedrunRecord record, SpeedrunPlayerInfo info) {
    public static final Codec<SpeedrunRecordHolder> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    SpeedrunRecord.CODEC.fieldOf("record").forGetter(SpeedrunRecordHolder::record),
                    SpeedrunPlayerInfo.MAP_CODEC.forGetter(SpeedrunRecordHolder::info)
            ).apply(instance, SpeedrunRecordHolder::new)
    );
}
