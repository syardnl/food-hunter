package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.HunterRank;
import com.example.myapplication.model.PetStage;

/** Maps total points to a rank and a pet stage. */
public final class RankRules {

    public static final int PRO_HUNTER_POINTS = 100;
    public static final int LEGEND_POINTS = 500;

    private RankRules() {
    }

    @NonNull
    public static HunterRank rankFor(int totalPoints) {
        if (totalPoints >= LEGEND_POINTS) {
            return HunterRank.LEGEND;
        }
        return totalPoints >= PRO_HUNTER_POINTS ? HunterRank.PRO_HUNTER : HunterRank.HUNTER;
    }

    @NonNull
    public static PetStage petStageFor(int totalPoints) {
        switch (rankFor(totalPoints)) {
            case LEGEND:
                return PetStage.LEGEND_NASI;
            case PRO_HUNTER:
                return PetStage.HUNTER_NASI;
            default:
                return PetStage.BABY_NASI;
        }
    }

    /** The stage after this one, or null after the last one. */
    @Nullable
    public static PetStage nextStage(@NonNull PetStage stage) {
        switch (stage) {
            case BABY_NASI:
                return PetStage.HUNTER_NASI;
            case HUNTER_NASI:
                return PetStage.LEGEND_NASI;
            default:
                return null;
        }
    }

    /** Points still missing for the next rank and pet stage, or 0 at the last one. */
    public static int pointsToNextStage(int totalPoints) {
        switch (rankFor(totalPoints)) {
            case LEGEND:
                return 0;
            case PRO_HUNTER:
                return LEGEND_POINTS - totalPoints;
            default:
                return PRO_HUNTER_POINTS - totalPoints;
        }
    }
}
