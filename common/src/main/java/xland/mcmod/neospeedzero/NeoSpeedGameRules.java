/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero;

import java.util.function.Predicate;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.gamerules.GameRuleCategory;

import xland.mcmod.neospeedzero.util.event.PlatformEvents;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

public final class NeoSpeedGameRules {
    private static final Predicate<? super MinecraftServer> PRE_announceSpeedruns;

    static {
        PRE_announceSpeedruns = PlatformEvents.getInstance().registerBooleanGameRule("announce_speedruns", GameRuleCategory.CHAT, true);
    }

    public static boolean announcesSpeedruns(MinecraftServer server) {
        return PRE_announceSpeedruns.test(server);
    }

    public static final Logger LOGGER = LogUtils.getLogger();

    private NeoSpeedGameRules() {}
}
