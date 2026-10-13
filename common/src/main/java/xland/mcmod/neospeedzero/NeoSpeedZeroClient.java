/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero;

import net.minecraft.client.KeyMapping;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import xland.mcmod.neospeedzero.util.DurationLocalizer;
import xland.mcmod.neospeedzero.util.event.PlatformEvents;
import xland.mcmod.neospeedzero.util.network.PlatformNetwork;
import xland.mcmod.neospeedzero.view.ViewPackets;

import com.mojang.blaze3d.platform.InputConstants;

@Environment(EnvType.CLIENT)
public final class NeoSpeedZeroClient {
    public static final KeyMapping KEY_VIEW = new KeyMapping(
            "key.neospeedzero.view",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_B,
            KeyMapping.Category.MISC
    );

    private NeoSpeedZeroClient() {}

    public static void initClient() {
        // Key
        PlatformEvents.getInstance().registerKeyMapping(KEY_VIEW);
        PlatformEvents.getInstance().postClientTick(() -> {
            if (KEY_VIEW.consumeClick()) {
                PlatformNetwork.getInstance().sendToServer(ViewPackets.Request.INSTANCE);
            }
        });
    }

    public static void initLangPatch() {
        // Time format
        DurationLocalizer.bootstrap();
    }
}
