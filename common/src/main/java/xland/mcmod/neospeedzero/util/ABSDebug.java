/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.util;

import java.util.function.Consumer;

import org.jetbrains.annotations.ApiStatus;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

@ApiStatus.Internal
public final class ABSDebug {
    private ABSDebug() {}
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int DEBUG = Integer.getInteger("ns0.debug", 0);

    public static boolean enabled(int x) {
        return DEBUG != 0 && ((1 << x) & DEBUG) != 0;
    }

    public static void debug(int x, Consumer<Logger> log) {
        if (enabled(x)) log.accept(LOGGER);
    }
}
