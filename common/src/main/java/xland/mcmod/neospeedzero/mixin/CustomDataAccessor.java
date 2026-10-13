/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;

import xland.mcmod.neospeedzero.util.access.CustomDataTagProvider;

import org.jspecify.annotations.NonNull;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// Since copyTag() consumes unnecessary resources, and we just
// read it without modification, getting it unsafely is reasonable.
@Mixin(CustomData.class)
interface CustomDataAccessor extends CustomDataTagProvider {
    @Accessor("tag")
    @Override
    @NonNull
    CompoundTag ns0$getUnsafe();
}
