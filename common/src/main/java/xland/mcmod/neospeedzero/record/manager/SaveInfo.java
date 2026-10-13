/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.record.manager;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import io.netty.buffer.ByteBuf;

public record SaveInfo(boolean onServerSave, long timestamp) {
    public SaveInfo(boolean onServerSave) {
        this(onServerSave, System.currentTimeMillis());
    }

    public static final StreamCodec<ByteBuf, SaveInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, SaveInfo::onServerSave,
            ByteBufCodecs.LONG, SaveInfo::timestamp,
            SaveInfo::new
    );
}
