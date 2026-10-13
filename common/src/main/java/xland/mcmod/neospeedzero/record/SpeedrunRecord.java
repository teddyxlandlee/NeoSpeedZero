/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.record;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.LongStream;

import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.NoticeDialog;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import xland.mcmod.neospeedzero.NeoSpeedMessages;
import xland.mcmod.neospeedzero.NeoSpeedTranslations;
import xland.mcmod.neospeedzero.difficulty.SpeedrunDifficulty;
import xland.mcmod.neospeedzero.util.DialogUtil;
import xland.mcmod.neospeedzero.util.TimeUtil;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Unmodifiable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.apache.commons.lang3.mutable.MutableLong;

public record SpeedrunRecord(
        SpeedrunGoalInfo goal,
        UUID recordId,
        @Unmodifiable List<SpeedrunChallenge> challenges,
        long[] collectedTimes,
        long startTime,
        MutableLong finishTime,
        SpeedrunDifficulty difficulty
) {
    public void markComplete(final int index, final long currentTime) {
        collectedTimes()[index] = currentTime;
    }

    public boolean shallComplete() {
        return Arrays.stream(collectedTimes()).allMatch(l -> l >= 0);
    }

    public boolean hasCompleted() {
        return finishTime().longValue() >= 0;
    }

    public int completedCount() {
        return ((int) Arrays.stream(collectedTimes()).filter(l -> l >= 0).count());
    }

    public int totalCount() {
        return challenges().size();
    }

    public Duration duration(long currentTime) {
        long ticks = currentTime - startTime();
        return Duration.ofSeconds(ticks / 20, (ticks % 20) * TimeUtil.TICK_TO_NANOS);
    }

    @Contract(value = "->new", pure = true)
    public Component snapshot() {
        return NeoSpeedMessages.snapshotFor(this, true);
    }

    @ApiStatus.Internal
    public SpeedrunRecord {
        goal = SpeedrunGoalInfo.Impl.of(goal);  // to stabilize the info
    }

    public SpeedrunRecord(
            SpeedrunGoalInfo goal,
            UUID recordId,
            List<SpeedrunChallenge> challenges,
            long startTime,
            SpeedrunDifficulty difficulty
    ) {
        this(
                goal, recordId, challenges,
                initLA(challenges.size()),  // collectedTimes
                startTime,
                new MutableLong(-1),    // finishTime
                difficulty
        );
    }

    private static long[] initLA(int size) {
        long[] l = new long[size];
        Arrays.fill(l, -1);
        return l;
    }

    public static final MapCodec<SpeedrunRecord> MAP_CODEC = createMapCodec().validate(SpeedrunRecord::validate);
    public static final Codec<SpeedrunRecord> CODEC = Codec.lazyInitialized(MAP_CODEC::codec);

    private static MapCodec<SpeedrunRecord> createMapCodec() {
        final Codec<MutableLong> mutableLongCodec = Codec.LONG.xmap(MutableLong::new, MutableLong::toLong);

        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                SpeedrunGoalInfo.Impl.MAP_CODEC.forGetter(SpeedrunRecord::goal),
                UUIDUtil.STRING_CODEC.fieldOf("recordId").forGetter(SpeedrunRecord::recordId),
                SpeedrunChallenge.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("challenges").forGetter(SpeedrunRecord::challenges),
                Codec.LONG_STREAM.xmap(LongStream::toArray, LongStream::of).fieldOf("collectedTimes").forGetter(SpeedrunRecord::collectedTimes),
                Codec.LONG.fieldOf("startTime").forGetter(SpeedrunRecord::startTime),
                mutableLongCodec.fieldOf("finishTime").forGetter(SpeedrunRecord::finishTime),
                SpeedrunDifficulty.CODEC.fieldOf("difficulty").forGetter(SpeedrunRecord::difficulty)
        ).apply(instance, SpeedrunRecord::new));
    }

    public DataResult<SpeedrunRecord> validate() {
        if (challenges().size() != collectedTimes().length) {
            return DataResult.error(() -> "Different sizes between challenges (" + challenges().size() + ") and collectedTimes (" + collectedTimes().length + ')');
        }
        return DataResult.success(this);
    }

    public Dialog asDialog() {
        List<DialogBody> dialogBodies = new ArrayList<>(challenges().size());
        int index = 0;
        final long[] timeMap = this.collectedTimes();
        for (SpeedrunChallenge challenge : challenges()) {
            ItemStack icon = challenge.icon();
            final long time = timeMap[index++];
            ChatFormatting color = time >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED;
            dialogBodies.add(DialogUtil.itemBody(
                    ItemStackTemplate.fromNonEmptyStack(icon),
                    Component.empty().append(icon.getHoverName()).withStyle(style -> {
                        style = style.withColor(color);
                        if (time >= 0) {
                            style = style.withHoverEvent(new HoverEvent.ShowText(NeoSpeedTranslations.CHALLENGE_FINISH_DURATION.createWithArgs(TimeUtil.duration(this, time))));
                        }
                        return style;
                    })
            ));
        }

        return new NoticeDialog(
                DialogUtil.commonDialogData(
                        NeoSpeedMessages.snapshotFor(this, false), false, dialogBodies
                ),
                NoticeDialog.DEFAULT_ACTION
        );
    }
}
