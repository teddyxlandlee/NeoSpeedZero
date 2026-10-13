/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.util.access;

import java.util.List;

import net.minecraft.advancements.predicates.EnchantmentPredicate;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface EnchantmentPredicateListProvider {
    List<EnchantmentPredicate> ns0$getEnchantments();
}
