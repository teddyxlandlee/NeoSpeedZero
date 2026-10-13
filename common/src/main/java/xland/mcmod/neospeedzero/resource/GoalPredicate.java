/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.resource;

import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;

import xland.mcmod.neospeedzero.NeoSpeedTranslations;
import xland.mcmod.neospeedzero.record.SpeedrunChallenge;

import org.jspecify.annotations.Nullable;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public sealed interface GoalPredicate permits GoalPredicate.OfItemPredicate, GoalPredicate.OfAdvancement {
    Optional<StatedIcon> icon();

    Stream<SpeedrunChallenge> stream();

    abstract sealed class OfItemPredicate implements GoalPredicate permits ItemGoalPredicate, OfItemPredicate.Basic {
        private final @Nullable StatedIcon statedIcon;
        protected final @Nullable ItemPredicate subPredicate;

        @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
        protected OfItemPredicate(Optional<StatedIcon> statedIcon, Optional<ItemPredicate> subPredicate) {
            this.statedIcon = statedIcon.orElse(null);
            this.subPredicate = subPredicate.orElse(null);
        }

        @Override
        public Optional<StatedIcon> icon() {
            return Optional.ofNullable(statedIcon);
        }

        public static ItemStackTemplate theAnyApple() {
            return new ItemStackTemplate(
                    Items.APPLE,
                    DataComponentPatch.builder()
                            .set(DataComponents.ITEM_NAME, NeoSpeedTranslations.EXTRA_REQUIREMENTS_ANY_ITEM.create())
                            .build()
            );
        }

        @Override
        public Stream<SpeedrunChallenge> stream() {
            ItemPredicate itemPredicate = subPredicate;
            if (itemPredicate == null) {
                itemPredicate = ItemPredicate.Builder.item().build();   // Any
            }

            return Stream.of(SpeedrunChallenge.of(Either.left(itemPredicate), theAnyApple(), icon()));
        }

        static final class Basic extends OfItemPredicate {
            @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
            Basic(Optional<StatedIcon> statedIcon, Optional<ItemPredicate> subPredicate) {
                super(statedIcon, subPredicate);
            }

            public static final Codec<Basic> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    StatedIcon.CODEC.optionalFieldOf("icon").forGetter(OfItemPredicate::icon),
                    ItemPredicate.CODEC.optionalFieldOf("item_predicate").forGetter(p -> Optional.ofNullable(p.subPredicate))
            ).apply(instance, Basic::new));
        }

        // Avoid classloading deadlock
        public static final Codec<OfItemPredicate> CODEC = Codec.lazyInitialized(() -> Codec.either(/*primary=*/ItemGoalPredicate.CODEC, /*secondary=*/Basic.CODEC).xmap(
                either -> either.map(Function.identity(), Function.identity()),
                p -> switch (p) {
                    case ItemGoalPredicate itemGoalPredicate -> Either.left(itemGoalPredicate);
                    case Basic basic -> Either.right(basic);
                }
        ));
    }

    record OfAdvancement(ResourceKey<Advancement> advancementKey, @Override Optional<StatedIcon> icon) implements GoalPredicate {
        public static final Codec<OfAdvancement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceKey.codec(Registries.ADVANCEMENT).fieldOf("advancement").forGetter(OfAdvancement::advancementKey),
                StatedIcon.CODEC.optionalFieldOf("icon").forGetter(OfAdvancement::icon)
        ).apply(instance, OfAdvancement::new));

        public static ItemStackTemplate generatedIcon() {
            return new ItemStackTemplate(Items.GRASS_BLOCK);
        }

        @Override
        public Stream<SpeedrunChallenge> stream() {
            return Stream.of(SpeedrunChallenge.of(Either.right(advancementKey), generatedIcon(), icon));
        }
    }

    Codec<GoalPredicate> CODEC = Codec.lazyInitialized(() -> Codec.either(OfAdvancement.CODEC, OfItemPredicate.CODEC).xmap(
            either -> either.map(Function.identity(), Function.identity()),
            p -> switch (p) {   // sealed
                case OfAdvancement ofAdvancement -> Either.left(ofAdvancement);
                case OfItemPredicate ofItemPredicate -> Either.right(ofItemPredicate);
            }
    ));
}
