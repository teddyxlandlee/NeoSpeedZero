/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.util;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Objects;
import java.util.ServiceLoader;

import xland.mcmod.neospeedzero.util.event.PlatformEvents;
import xland.mcmod.neospeedzero.util.network.PlatformNetwork;

import org.jetbrains.annotations.UnknownNullability;

public abstract class PlatformAPI {
    // From DurationLocalizer$LangPatchProber
    public abstract boolean isLangPatchAvailable();

    public abstract PlatformEvents events();

    public abstract PlatformNetwork network();

    protected PlatformAPI() {
        Objects.requireNonNull(
                this.getClass().getDeclaredAnnotation(Implementation.class),
                "Implementations of PlatformAPI must be annotated with @PlatformAPI.Implementation"
        );
    }

    private static volatile @UnknownNullability PlatformAPI instance;

    public static PlatformAPI getInstance() {
        if (instance == null) {
            synchronized (PlatformAPI.class) {
                if (instance == null) {
                    instance = probe();
                }
            }
        }
        return instance;
    }


    private static PlatformAPI probe() {
        final Platform currentPlatform = Platform.detect();
        // PaperPluginClassLoader can load service files from the JAR. This classloader loads the plugin class
        // However, the context classloader can't.
        final var serviceLoader = currentPlatform != Platform.PAPER ? ServiceLoader.load(PlatformAPI.class) :
                ServiceLoader.load(PlatformAPI.class, lookupPaperClassLoader());
        final List<ServiceLoader.Provider<PlatformAPI>> providers = serviceLoader.stream()
                .filter(provider -> {
                    final Class<? extends PlatformAPI> implClass = provider.type();
                    final Implementation annotation = implClass.getDeclaredAnnotation(Implementation.class);
                    return annotation != null && currentPlatform == annotation.value();
                })
                .toList();
        switch (providers.size()) {
            case 0 -> throw new IllegalStateException(
                    "Cannot find service PlatformAPI under platform " + currentPlatform
            );
            case 1 -> {}
            default -> throw new IllegalStateException(
                    "Found multiple implementations of service PlatformAPI under platform " + currentPlatform + ": " + providers
            );
        }
        return providers.getFirst().get();
    }

    private static ClassLoader lookupPaperClassLoader() {
        final String pluginName = "NeoSpeedZero";   // see paper-plugin.yml

        var lookup = MethodHandles.lookup();
        try {
            Class<?> bukkitClass = lookup.findClass("org.bukkit.Bukkit");
            Class<?> pluginManagerClass = lookup.findClass("org.bukkit.plugin.PluginManager");
            MethodHandle handle = lookup.unreflect(pluginManagerClass.getMethod("getPlugin", String.class));
            handle = MethodHandles.collectArguments(handle, 0, lookup.findStatic(
                    bukkitClass, "getPluginManager", MethodType.methodType(pluginManagerClass)
            ));
            return handle.invoke(pluginName).getClass().getClassLoader();
        } catch (Throwable e) {
            throw new RuntimeException("Failed to lookup Paper classloader", e);
        }
    }

    public enum Platform {
        FABRIC("net.fabricmc.loader.api.FabricLoader"),
        FORGE("net.minecraftforge.versions.forge.ForgeVersion"),
        NEO("net.neoforged.fml.ModLoader"),
        PAPER("io.papermc.paper.ServerBuildInfo"),
        ;
        private final String declaredClass;

        Platform(String declaredClass) {
            this.declaredClass = declaredClass;
        }

        private static @UnknownNullability Platform detected;

        public static Platform detect() {
            if (detected == null) {
                var lookup = MethodHandles.lookup();
                Platform detected0 = null;
                for (Platform platform : values()) {
                    try {
                        lookup.findClass(platform.declaredClass);
                    } catch (ClassNotFoundException | IllegalAccessException e) {
                        if (e instanceof IllegalAccessException) {
                            org.slf4j.LoggerFactory.getLogger(Platform.class).error(
                                    "Inaccessible class {} found when probing for platform {}",
                                    platform.declaredClass, platform, e
                            );
                        }
                        continue;
                    }
                    detected0 = platform;
                    break;
                }
                if (detected0 == null) {
                    throw new IllegalStateException("Unknown platform");
                }
                detected = detected0;
            }

            return detected;
        }
    }

    @Retention(RetentionPolicy.RUNTIME)
    public @interface Implementation {
        Platform value();
    }
}
