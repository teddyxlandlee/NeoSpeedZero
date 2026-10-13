/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.record.manager;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.UnmodifiableView;

import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;

public record SpeedrunPlayerInfo(UUID host, Set<UUID> participants) {
    public static final StreamCodec<ByteBuf, SpeedrunPlayerInfo> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SpeedrunPlayerInfo::host,
            ByteBufCodecs.collection(LinkedHashSet::new, UUIDUtil.STREAM_CODEC), SpeedrunPlayerInfo::participants,
            SpeedrunPlayerInfo::new
    );
    public static final MapCodec<SpeedrunPlayerInfo> MAP_CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    UUIDUtil.CODEC.fieldOf("host").forGetter(SpeedrunPlayerInfo::host),
                    UUIDUtil.CODEC_LINKED_SET.fieldOf("participants").forGetter(SpeedrunPlayerInfo::participants)
            ).apply(instance, SpeedrunPlayerInfo::new)
    );

    public SpeedrunPlayerInfo(UUID host) {
        this(host, new LinkedHashSet<>());
    }

    @Contract(pure = true)
    public @UnmodifiableView Set<UUID> getAllPlayers() {
        return ImmutableSet.<UUID>builderWithExpectedSize(participants().size() + 1)
                .add(host())
                .addAll(participants())
                .build();
    }

    public PlayerRole getPlayerRole(UUID playerId) {
        if (Objects.equals(playerId, host()))
            return PlayerRole.HOST;
        else if (participants().contains(playerId))
            return PlayerRole.PARTICIPANT;
        else
            return PlayerRole.NONE;
    }
}
