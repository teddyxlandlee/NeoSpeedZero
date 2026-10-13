/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.resource.loader;

import java.util.Map;

import net.minecraft.core.Registry;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;

import xland.mcmod.neospeedzero.NeoSpeedZero;
import xland.mcmod.neospeedzero.resource.SpeedrunGoal;
import xland.mcmod.neospeedzero.util.event.PlatformEvents;

import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

import com.google.common.collect.ImmutableMap;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

@NullMarked
public class SpeedrunGoalManager extends SimpleJsonResourceReloadListener<SpeedrunGoal> {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final Identifier GOAL_KEY_ID = Identifier.fromNamespaceAndPath(NeoSpeedZero.MOD_ID, "goals");
    public static final ResourceKey<Registry<SpeedrunGoal>> GOAL_KEY = ResourceKey.createRegistryKey(GOAL_KEY_ID);

    private SpeedrunGoalManager() {
        super(SpeedrunGoal.CODEC, FileToIdConverter.registry(GOAL_KEY));
    }

    public static void registerEvents() {
        PlatformEvents.getInstance().registerResourceReloadListener(GOAL_KEY_ID, SpeedrunGoalManager::new);
    }

    @Override
    protected void apply(Map<Identifier, SpeedrunGoal> map, ResourceManager resourceManager, ProfilerFiller profiler) {
        this.applyMap(map);
    }

    @ApiStatus.Internal
    public Map<Identifier, SpeedrunGoal> prepare(ResourceManager manager) {
        return this.prepare(manager, Profiler.get());
    }

    public void applyMap(Map<Identifier, SpeedrunGoal> map) {
        final ImmutableMap.Builder<Identifier, SpeedrunGoal.Holder> builder = ImmutableMap.builder();
        map.forEach((id, goal) -> builder.put(id, new SpeedrunGoal.Holder(id, goal)));
        SpeedrunGoal.Holder.setHolders(builder.buildOrThrow());
        LOGGER.info("Updated SpeedrunGoal.Holder");
    }
}
