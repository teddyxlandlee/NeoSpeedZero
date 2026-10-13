/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.util.event;

import org.jspecify.annotations.Nullable;

enum ActionResultImpl implements ActionResult {
    INTERRUPT_SUCCESS(Boolean.TRUE),
    INTERRUPT_FAILURE(Boolean.FALSE),
    PASS(null),
    ;

    @Override
    public @Nullable Boolean asTriState() {
        return asTriState;
    }

    private final Boolean asTriState;

    ActionResultImpl(Boolean asTriState) {
        this.asTriState = asTriState;
    }
}
