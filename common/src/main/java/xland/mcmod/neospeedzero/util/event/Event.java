/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.util.event;

import java.util.function.Function;

import org.jspecify.annotations.NonNull;

@SuppressWarnings("unused")
public sealed interface Event<T, I> permits Events {
    static <T, I> Event<T, I> of(@NonNull Function<? super Iterable<? extends T>, ? extends I> merger) {
        return new Events<>(merger);
    }

    I invoker();
    
    void register(T listener);

    void unregister(T listener);
    
    boolean isRegistered(T listener);
    
    void clearListeners();
}
