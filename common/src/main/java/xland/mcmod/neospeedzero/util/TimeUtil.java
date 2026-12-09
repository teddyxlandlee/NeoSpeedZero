/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.util;

import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import net.minecraft.network.chat.Component;

import xland.mcmod.neospeedzero.record.SpeedrunRecord;

import org.apache.commons.lang3.time.DurationFormatUtils;

public final class TimeUtil {
    public static final long TICK_TO_NANOS = 50000000L;
    static final String PLACEHOLDER_KEY = "message.neospeedzero.duration.placeholder2";

    public static Component duration(SpeedrunRecord record, long currentTime) {
        Duration duration = record.duration(currentTime);
        long millis = duration.toMillis();
        // We simply use HMS format now
        // TODO: i18n format
        if (millis < 0) {
            return Component.literal("???");
        }
        String formattedDuration = DurationFormatUtils.formatDurationHMS(millis);
        return Component.translatableWithFallback(
                PLACEHOLDER_KEY,    // "%s"
                /*fallback=*/formattedDuration,         // only used in LangPatch
                /*args=*/formattedDuration
        );
    }

    private TimeUtil() {}

    public static final DateTimeFormatter SLASHED_DATE = DateTimeFormatter.ofPattern("uuuu/MM/dd", Locale.ROOT);
}
