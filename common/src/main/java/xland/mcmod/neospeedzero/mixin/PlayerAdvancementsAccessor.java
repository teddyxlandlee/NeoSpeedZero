/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.mixin;

import java.util.Map;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.PlayerAdvancements;

import xland.mcmod.neospeedzero.util.access.AdvancementProgressGetter;

import org.jspecify.annotations.NullMarked;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerAdvancements.class)
interface PlayerAdvancementsAccessor extends AdvancementProgressGetter {
    @Accessor("progress")
    @Override
    @NullMarked
    Map<AdvancementHolder, AdvancementProgress> ns0$progress();
}
