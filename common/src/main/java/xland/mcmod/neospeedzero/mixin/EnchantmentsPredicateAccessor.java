/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.mixin;

import java.util.List;

import net.minecraft.advancements.predicates.EnchantmentPredicate;
import net.minecraft.core.component.predicates.EnchantmentsPredicate;

import xland.mcmod.neospeedzero.util.access.EnchantmentPredicateListProvider;

import org.jspecify.annotations.NullMarked;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EnchantmentsPredicate.class)
interface EnchantmentsPredicateAccessor extends EnchantmentPredicateListProvider {
    @Invoker("enchantments")
    @Override
    @NullMarked
    List<EnchantmentPredicate> ns0$getEnchantments();
}
