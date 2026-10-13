/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.mixin;

import java.util.Optional;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;

import xland.mcmod.neospeedzero.record.SpeedrunRecord;
import xland.mcmod.neospeedzero.record.manager.NeoSpeedPlayer;
import xland.mcmod.neospeedzero.record.manager.NeoSpeedServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @Inject(
            method = "readAdditionalSaveData",
            at = @At("RETURN")
    )
    private void onReadData(ValueInput input, CallbackInfo ci) {
        Optional<SpeedrunRecord> optionalLegacyRecord = input.read("neospeedzero:speedrun_record", SpeedrunRecord.CODEC);
        if (optionalLegacyRecord.isPresent()) {
            MinecraftServer server = NeoSpeedPlayer.getServer((ServerPlayer)(Object)this);
            NeoSpeedServer.getRecordManager(server).registerLegacyRecord(ServerPlayer.class.cast(this), optionalLegacyRecord.get());
        }
    }
}
