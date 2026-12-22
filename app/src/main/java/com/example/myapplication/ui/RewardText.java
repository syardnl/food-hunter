package com.example.myapplication.ui;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.myapplication.R;
import com.example.myapplication.data.RewardRepository.Result;
import com.example.myapplication.model.PetStage;
import com.example.myapplication.util.GameRules;

/** Says what a reward gave, after something else was saved. */
public final class RewardText {

    private RewardText() {
    }

    /**
     * @param done what was saved, such as "Review saved"
     * @param reward null if the points could not be added
     */
    @NonNull
    public static String of(@NonNull Context context, @NonNull String done,
            @Nullable Result reward) {
        if (reward == null) {
            return context.getString(R.string.reward_failed, done);
        }
        if (reward.pointsAwarded > 0) {
            String text = context.getString(R.string.points_awarded, done, reward.pointsAwarded);
            if (GameRules.levelledUp(reward.totalPoints - reward.pointsAwarded,
                    reward.totalPoints)) {
                text = context.getString(R.string.reward_level_up, text,
                        GameRules.levelFor(reward.totalPoints));
            }
            return reward.evolvedTo == null ? text : text + ". "
                    + context.getString(R.string.pet_evolved,
                            context.getString(stage(reward.evolvedTo)));
        }
        if (reward.refusal != null) {
            switch (reward.refusal) {
                case DAILY_SPOT_LIMIT:
                    return context.getString(R.string.reward_spot_limit, done);
                case SAME_SPOT_REWARDED:
                    return context.getString(R.string.reward_same_spot, done);
                default:
                    return done;
            }
        }
        return done;
    }

    @StringRes
    public static int stage(@NonNull PetStage stage) {
        switch (stage) {
            case LEGEND_NASI:
                return R.string.pet_stage_legend;
            case HUNTER_NASI:
                return R.string.pet_stage_hunter;
            default:
                return R.string.pet_stage_baby;
        }
    }
}
