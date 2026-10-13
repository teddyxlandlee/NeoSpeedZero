/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.util.access;

import java.util.Map;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface AdvancementProgressGetter {
    Map<AdvancementHolder, AdvancementProgress> ns0$progress();
}
