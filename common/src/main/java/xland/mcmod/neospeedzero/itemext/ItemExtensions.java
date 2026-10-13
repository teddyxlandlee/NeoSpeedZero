/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.itemext;

import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import xland.mcmod.neospeedzero.NeoSpeedTranslations;
import xland.mcmod.neospeedzero.NeoSpeedZero;
import xland.mcmod.neospeedzero.util.access.PlatformAccess;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public interface ItemExtensions {
    String TAG_MOD_GIVEN = NeoSpeedZero.MOD_ID + "_given_item";
    String TAG_INFINITE_FIREWORK = "infinite_firework";

    static ItemStack commonFireworks(UUID recordId) {
        ItemStack itemStack = new ItemStack(Items.FIREWORK_ROCKET, 64);
        patchModGiven(itemStack, recordId);
        return itemStack;
    }

    static ItemStack infiniteFireworks(UUID recordId) {
        ItemStack itemStack = commonFireworks(recordId);
        CustomData.update(
                DataComponents.CUSTOM_DATA, itemStack,
                tag -> tag.putBoolean(TAG_INFINITE_FIREWORK, true)
        );
        return itemStack;
    }

    static ItemStack commonElytra(UUID recordId) {
        ItemStack itemStack = Items.ELYTRA.getDefaultInstance();
        patchModGiven(itemStack, recordId);
        return itemStack;
    }

    static ItemStack infiniteElytra(UUID recordId) {
        ItemStack itemStack = commonElytra(recordId);
        itemStack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        return itemStack;
    }

    private static void patchModGiven(ItemStack stack, UUID recordId) {
        CustomData.update(
                DataComponents.CUSTOM_DATA, stack,
                tag -> tag.putIntArray(TAG_MOD_GIVEN, UUIDUtil.uuidToIntArray(recordId))
        );
        stack.update(DataComponents.LORE, ItemLore.EMPTY, lore -> {
            // Append "Speedrunners only" tip
            return lore.withLineAdded(NeoSpeedTranslations.MOD_GIVEN.create());
        });
    }

    static boolean matchesRecordId(ItemStack stack, @Nullable UUID recordId) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return true;    // Not marked

        // we just read, not write
        CompoundTag rawTag = PlatformAccess.wrap(customData).ns0$getUnsafe();
        Optional<int[]> intArray = rawTag.getIntArray(TAG_MOD_GIVEN);
        return intArray.map(
                        // If marked, then a record must be present and matched.
                    ints -> recordId != null && Arrays.equals(ints, UUIDUtil.uuidToIntArray(recordId))
                )
                .orElse(true);  // Not marked
    }

    static boolean isModGivenItem(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return false;

        return PlatformAccess.wrap(customData).ns0$getUnsafe().contains(TAG_MOD_GIVEN);
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    static boolean isInfiniteFirework(ItemStack stack) {
        if (!stack.is(Items.FIREWORK_ROCKET)) return false;
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return false;

        // we just read, not write
        CompoundTag rawTag = PlatformAccess.wrap(customData).ns0$getUnsafe();
        return rawTag.getBooleanOr(TAG_INFINITE_FIREWORK, false);
    }

    static void give(ServerPlayer player, ItemStack stack) {
        if (!player.addItem(stack)) {
            // Reference: CompassItem.useOn()
            player.drop(stack, false, Prediction.PREDICTED);
        }
    }
}
