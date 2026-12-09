/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.util;

import java.util.Arrays;
import java.util.Objects;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import org.jetbrains.annotations.UnknownNullability;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract sealed class TranslatableComponentFactory implements java.io.Serializable {
    private final String key;
    private final String fallback;

    public static NoArgs noArgs(String key, String fallback) {
        return new NoArgs(key, fallback);
    }

    public static WithArgs withArgs(String key, String fallback) {
        return new WithArgs(key, fallback);
    }

    public static final class NoArgs extends TranslatableComponentFactory {
        private NoArgs(String key, String fallback) {
            super(key, fallback);
        }

        public MutableComponent create() {
            return Component.translatableWithFallback(getKey(), getFallback());
        }
    }

    public static final class WithArgs extends TranslatableComponentFactory {
        private WithArgs(String key, String fallback) {
            super(key, fallback);
        }

        private static Object mapArgument(@UnknownNullability Object arg) {
            // See TranslatableContents.isAllowedPrimitiveArgument()
            return switch (arg) {
                case String _, Number _, Boolean _, Component _ -> arg;
                case null, default -> String.valueOf(arg);
            };
        }

        public MutableComponent createWithArgs(@UnknownNullability Object... args) {
            args = Arrays.stream(args).map(WithArgs::mapArgument).toArray();
            // runtime type: Object[]
            return Component.translatableWithFallback(getKey(), getFallback(), args);
        }
    }

    private TranslatableComponentFactory(String key, String fallback) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(fallback, "fallback");
        this.key = key;
        this.fallback = fallback;
    }

    // Utilities
    public final String getKey() {
        return key;
    }

    public final String getFallback() {
        return fallback;
    }

    // Serial
    private record SerProxy(String key, String fallback, boolean withArgs) implements java.io.Serializable {
        @java.io.Serial
        private static final long serialVersionUID = 1L;

        @java.io.Serial
        private Object readResolve() {
            return withArgs ? TranslatableComponentFactory.withArgs(key, fallback) : TranslatableComponentFactory.noArgs(key, fallback);
        }
    }

    @java.io.Serial
    private Object writeReplace() {
        return new SerProxy(key, fallback, this instanceof WithArgs);
    }

    @java.io.Serial
    private void readObject(java.io.ObjectInputStream stream) throws java.io.InvalidObjectException {
        throw new java.io.InvalidObjectException("Proxy required");
    }
}
