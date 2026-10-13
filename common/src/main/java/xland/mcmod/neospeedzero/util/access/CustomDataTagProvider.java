/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.util.access;

import net.minecraft.nbt.CompoundTag;

import org.jspecify.annotations.NonNull;

public interface CustomDataTagProvider {
    @NonNull
    CompoundTag ns0$getUnsafe();
}
