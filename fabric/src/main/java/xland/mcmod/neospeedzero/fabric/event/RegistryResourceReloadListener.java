/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.fabric.event;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;

import net.minecraft.core.HolderLookup;
import net.minecraft.server.packs.resources.PreparableReloadListener;

import net.fabricmc.fabric.api.resource.v1.ResourceLoader;

import org.jspecify.annotations.NullMarked;

/**
 * Defers listener creation until the reload starts, when Fabric exposes the
 * registry lookup through the shared reload state.
 */
@NullMarked
final class RegistryResourceReloadListener implements PreparableReloadListener {
    private final Function<HolderLookup.Provider, PreparableReloadListener> factory;

    RegistryResourceReloadListener(Function<HolderLookup.Provider, PreparableReloadListener> factory) {
        this.factory = Objects.requireNonNull(factory, "factory cannot be null.");
    }

    @Override
    public CompletableFuture<Void> reload(SharedState sharedState, Executor taskExecutor, PreparationBarrier preparationBarrier, Executor reloadExecutor) {
        HolderLookup.Provider provider = sharedState.get(ResourceLoader.REGISTRY_LOOKUP_KEY);
        return factory.apply(provider).reload(sharedState, taskExecutor, preparationBarrier, reloadExecutor);
    }
}
