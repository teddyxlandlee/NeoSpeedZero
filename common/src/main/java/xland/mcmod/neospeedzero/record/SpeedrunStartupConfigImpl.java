/*
 * NeoSpeedZero: load customizable datapack-driven speedrun goals.
 * Copyright (C) 2025-2026 teddyxlandlee
 * SPDX-License-Identifier: AGPL-3.0-only
 */
package xland.mcmod.neospeedzero.record;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.resources.Identifier;

import xland.mcmod.neospeedzero.NeoSpeedTranslations;
import xland.mcmod.neospeedzero.api.SpeedrunDifficulties;
import xland.mcmod.neospeedzero.api.SpeedrunStartupConfig;
import xland.mcmod.neospeedzero.difficulty.SpeedrunDifficulty;
import xland.mcmod.neospeedzero.resource.GoalPredicate;
import xland.mcmod.neospeedzero.resource.SpeedrunGoal;

import org.jetbrains.annotations.UnknownNullability;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;

public record SpeedrunStartupConfigImpl(
        @Override SpeedrunGoal.Holder goal,
        @Override SpeedrunDifficulty difficulty,
        UUID recordId
) implements SpeedrunStartupConfig {
    @Override
    public SpeedrunRecord createRecord(long currentTime) {
        SpeedrunGoal.Holder goal = goal();
        List<SpeedrunChallenge> challenges = goal.goal().predicates().stream().flatMap(GoalPredicate::stream).toList();
        return new SpeedrunRecord(
                goal, recordId(), challenges, currentTime, difficulty()
        );
    }

    public static final class BuilderImpl implements Builder {
        private SpeedrunGoal.@UnknownNullability Holder goal;
        // Here we have default difficulty
        private SpeedrunDifficulty difficulty = SpeedrunDifficulty.getDefault();

        @Override
        public Builder goal(SpeedrunGoal.Holder goal) {
            Objects.requireNonNull(goal, "goal");
            this.goal = goal;
            return this;
        }

        @Override
        public Builder difficulty(SpeedrunDifficulty difficulty) {
            Objects.requireNonNull(difficulty, "difficulty");
            this.difficulty = difficulty;
            return this;
        }

        @Override
        public SpeedrunStartupConfig build() {
            Objects.requireNonNull(goal, "Missing goal");
            final UUID recordId = UUID.randomUUID();
            return new SpeedrunStartupConfigImpl(goal, difficulty, recordId);
        }

        private static final DynamicCommandExceptionType EX_INVALID_GOAL = new DynamicCommandExceptionType(
                obj -> NeoSpeedTranslations.COMMAND_MISSING_GOAL.createWithArgs(String.valueOf(obj))
        );
        private static final DynamicCommandExceptionType EX_INVALID_DIFFICULTY = new DynamicCommandExceptionType(
                obj -> NeoSpeedTranslations.COMMAND_MISSING_DIFFICULTY.createWithArgs(String.valueOf(obj))
        );

        @Override
        public Builder goal(Identifier id) throws CommandSyntaxException {
            SpeedrunGoal.Holder holder = SpeedrunGoal.Holder.holders().get(id);
            if (holder == null) throw EX_INVALID_GOAL.create(id);
            return this.goal(holder);
        }

        @Override
        public Builder difficulty(Identifier id) throws CommandSyntaxException {
            SpeedrunDifficulty speedrunDifficulty = SpeedrunDifficulties.get(id);
            if (speedrunDifficulty == null) throw EX_INVALID_DIFFICULTY.create(id);
            return this.difficulty(speedrunDifficulty);
        }
    }
}
