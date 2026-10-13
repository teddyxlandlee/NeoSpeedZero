/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.resource;

import java.util.*;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.*;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.input.SingleOptionInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import xland.mcmod.neospeedzero.NeoSpeedTranslations;
import xland.mcmod.neospeedzero.api.SpeedrunDifficulties;
import xland.mcmod.neospeedzero.difficulty.SpeedrunDifficulty;
import xland.mcmod.neospeedzero.record.SpeedrunGoalInfo;
import xland.mcmod.neospeedzero.util.DialogUtil;

import org.jetbrains.annotations.Unmodifiable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record SpeedrunGoal(ItemStackTemplate icon, Component display, List<GoalPredicate> predicates) {
    public static final Codec<SpeedrunGoal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("icon").forGetter(SpeedrunGoal::icon),
            ComponentSerialization.CODEC.fieldOf("display").forGetter(SpeedrunGoal::display),
            GoalPredicate.CODEC.listOf().fieldOf("predicates").forGetter(SpeedrunGoal::predicates)
    ).apply(instance, SpeedrunGoal::new));

    public record Holder(@Override Identifier id, SpeedrunGoal goal) implements Comparable<Holder>, SpeedrunGoalInfo {
        private static volatile Map<Identifier, Holder> wrappedHolders = Collections.emptyMap();

        public static @Unmodifiable Map<Identifier, Holder> holders() {
            return Collections.unmodifiableMap(wrappedHolders);
        }

        public static void clearHolders() {
            wrappedHolders = Collections.emptyMap();
        }

        public static void setHolders(Map<Identifier, Holder> holders) {
            wrappedHolders = holders;
        }

        @Override
        public int compareTo(SpeedrunGoal.Holder o) {
            // Key first
            int result = id.getNamespace().compareTo(o.id.getNamespace());
            if (result == 0) result = id.getPath().compareTo(o.id.getPath());
            return result;
        }

        @Override
        public Component display() {
            return goal().display();
        }

        @Override
        public ItemStack icon() {
            return goal().icon().create();
        }

        public static Dialog toDialog() {
            List<DialogBody> dialogBodies = wrappedHolders.values().stream()
                    .sorted()
                    .<DialogBody>map(holder -> {
                        // should click to startup config dialog
                        return DialogUtil.itemBody(
                                holder.goal().icon(),
                                holder.goal().display().copy().withStyle(
                                        style -> style.withClickEvent(new ClickEvent.ShowDialog(
                                                net.minecraft.core.Holder.direct(holder.configDialog())
                                        ))
                                )
                        );
                    })
                    .toList();
            return new NoticeDialog(
                    DialogUtil.commonDialogData(
                            NeoSpeedTranslations.DIALOG_GOALS.create(),
                            true,
                            dialogBodies
                    ),
                    NoticeDialog.DEFAULT_ACTION
            );
        }

        private Dialog configDialog() {
            List<SingleOptionInput.Entry> entries = SpeedrunDifficulties.entries().stream()
                    .map(entry -> {
                        // initial: default
                        return new SingleOptionInput.Entry(
                                entry.getKey().toString(),
                                Optional.of(entry.getValue().displayedNameHoverable()),
                                entry.getValue() == SpeedrunDifficulty.getDefault()
                        );
                    })
                    .toList();
            return new ConfirmationDialog(
                    DialogUtil.commonDialogData(
                            NeoSpeedTranslations.DIALOG_STARTUP_GOAL.createWithArgs(goal().display()),
                            Collections.singletonList(new Input(
                                    "difficulty",
                                    DialogUtil.singleOptionInput(
                                            NeoSpeedTranslations.DIALOG_SELECT_DIFFICULTY.create(),
                                            entries
                                    )
                            ))
                    ),
                    new ActionButton(   // yes
                            DialogUtil.commonButtonData(CommonComponents.GUI_PROCEED),
                            Optional.of(DialogUtil.commandTemplate("/neospeed start " + id() + " $(difficulty)"))
                    ),
                    new ActionButton(   // no
                            DialogUtil.commonButtonData(CommonComponents.GUI_CANCEL),
                            Optional.of(new StaticAction(new ClickEvent.RunCommand("/neospeed list")))
                    )
            );
        }
    }
}
