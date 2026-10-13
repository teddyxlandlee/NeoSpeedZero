/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.util.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public interface ServerToClientPayload extends CustomPacketPayload {
    @Environment(EnvType.CLIENT)
    void onClientReceive();
}
