/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.resource.loader;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;

import xland.mcmod.neospeedzero.NeoSpeedZero;
import xland.mcmod.neospeedzero.resource.SpeedrunGoal;
import xland.mcmod.neospeedzero.util.event.PlatformEvents;

import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import org.slf4j.Logger;

@NullMarked
public class SpeedrunGoalManager extends SimplePreparableReloadListener<Map<Identifier, SpeedrunGoal>> {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final Identifier GOAL_KEY_ID = Identifier.fromNamespaceAndPath(NeoSpeedZero.MOD_ID, "goals");
    public static final ResourceKey<Registry<SpeedrunGoal>> GOAL_KEY = ResourceKey.createRegistryKey(GOAL_KEY_ID);
    /**
     * NeoSpeedZero's datapack layout: {@code data/<namespace>/neospeedzero/goals/<id>.json}.
     * Do not rely on the registry directory layout here: Fabric/NeoForge prepend the registry
     * namespace, while vanilla (Paper) does not.
     */
    private static final FileToIdConverter LISTER = FileToIdConverter.json(NeoSpeedZero.MOD_ID + "/goals");

    private final HolderLookup.Provider registries;

    private SpeedrunGoalManager(HolderLookup.Provider registries) {
        this.registries = registries;
    }

    public static void registerEvents() {
        // Decoding goals requires a registry-aware ops: predicates may reference
        // item tags (e.g. "#speedabc:y") or item/advancement holders.
        PlatformEvents.getInstance().registerResourceReloadListener(GOAL_KEY_ID, SpeedrunGoalManager::new);
    }

    @Override
    protected Map<Identifier, SpeedrunGoal> prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        // SimpleJsonResourceReloadListener no longer accepts a registry lookup since 26.3,
        // so we parse the files ourselves with RegistryOps to keep holder/tag resolution working.
        final DynamicOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, this.registries);
        final Map<Identifier, SpeedrunGoal> result = new HashMap<>();

        for (Map.Entry<Identifier, Resource> entry : LISTER.listMatchingResources(resourceManager).entrySet()) {
            final Identifier location = entry.getKey();
            final Identifier id = LISTER.fileToId(location);

            try (Reader reader = entry.getValue().openAsReader()) {
                SpeedrunGoal.CODEC.parse(ops, StrictJsonParser.parse(reader))
                        .ifSuccess(parsed -> {
                            if (result.putIfAbsent(id, parsed) != null) {
                                throw new IllegalStateException("Duplicate data file ignored with ID " + id);
                            }
                        })
                        .ifError(error -> LOGGER.error("Couldn't parse data file '{}' from '{}': {}", id, location, error));
            } catch (JsonParseException | IllegalArgumentException | IOException e) {
                LOGGER.error("Couldn't parse data file '{}' from '{}'", id, location, e);
            }
        }

        return result;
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
