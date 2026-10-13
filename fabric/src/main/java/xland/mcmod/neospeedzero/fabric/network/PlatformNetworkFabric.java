/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.fabric.network;

import java.util.Collection;
import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientCommonPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

import xland.mcmod.neospeedzero.util.network.PlatformNetwork;
import xland.mcmod.neospeedzero.util.network.ServerToClientPayload;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlatformNetworkFabric extends PlatformNetwork {
    private PlatformNetworkFabric() {}
    private static final PlatformNetworkFabric INSTANCE = new PlatformNetworkFabric();
    public static PlatformNetworkFabric getInstance() { return INSTANCE; }

    public <P extends CustomPacketPayload> void registerC2SImpl(
            CustomPacketPayload.TypeAndCodec<RegistryFriendlyByteBuf, P> typeAndCodec,
            Consumer<ServerPlayer> callback
    ) {
        PayloadTypeRegistry.serverboundPlay().register(typeAndCodec.type(), typeAndCodec.codec());
        ServerPlayNetworking.registerGlobalReceiver(
                typeAndCodec.type(), (_, context) -> callback.accept(context.player())
        );
    }

    public <C extends ServerToClientPayload> void registerS2CImpl(CustomPacketPayload.TypeAndCodec<RegistryFriendlyByteBuf, C> typeAndCodec) {
        PayloadTypeRegistry.clientboundPlay().register(typeAndCodec.type(), typeAndCodec.codec());
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            registerS2CReceiver(typeAndCodec);
        }
    }

    @Environment(EnvType.CLIENT)
    private static void registerS2CReceiver(CustomPacketPayload.TypeAndCodec<RegistryFriendlyByteBuf, ? extends ServerToClientPayload> typeAndCodec) {
        ClientPlayNetworking.registerGlobalReceiver(
                typeAndCodec.type(),
                (payload, _) -> payload.onClientReceive()
        );
    }

    @Environment(EnvType.CLIENT)
    public void sendToServer(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    public void sendToPlayer(ServerToClientPayload payload, ServerPlayer serverPlayer) {
        ServerPlayNetworking.send(serverPlayer, payload);
    }

    public void sendToPlayers(ServerToClientPayload payload, Collection<? extends ServerPlayer> players) {
        Packet<ClientCommonPacketListener> packet = ServerPlayNetworking.createClientboundPacket(payload);
        players.forEach(p -> p.connection.send(packet));
    }
}
