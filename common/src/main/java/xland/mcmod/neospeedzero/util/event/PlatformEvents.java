/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.util.event;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraft.client.KeyMapping;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gamerules.GameRuleCategory;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import xland.mcmod.neospeedzero.util.PlatformAPI;

import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

@ApiStatus.Internal
@NullMarked
public abstract class PlatformEvents {
    public static PlatformEvents getInstance() {
        return PlatformAPI.getInstance().events();
    }

    public abstract void whenServerStarting(Consumer<MinecraftServer> callback);

    public abstract void whenServerStopped(Consumer<MinecraftServer> callback);

    public void preServerPlayerTick(Consumer<ServerPlayer> callback) {
        prePlayerTick(player -> {
            if (player instanceof ServerPlayer) {
                callback.accept((ServerPlayer) player);
            }
        });
    }

    protected abstract void prePlayerTick(Consumer<Player> callback);

    public abstract void registerCommand(Supplier<LiteralArgumentBuilder<CommandSourceStack>> nodeBuilder);

    public abstract void registerResourceReloadListener(Identifier id, Function<HolderLookup.Provider, PreparableReloadListener> factory);

    public abstract Predicate<? super MinecraftServer> registerBooleanGameRule(String id, GameRuleCategory category, boolean defaultValue);

    @Environment(EnvType.CLIENT)
    // cannot make abstract because client-only Minecraft implementations are
    // not available on :paper:compileClasspath
    public void registerKeyMapping(KeyMapping keyMapping) {
        throw new UnsupportedOperationException("Wrong side");
    }

    @Environment(EnvType.CLIENT)
    public abstract void postClientTick(Runnable callback);
}
