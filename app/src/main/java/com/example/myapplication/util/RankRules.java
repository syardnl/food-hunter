package com.example.myapplication.util;

import androidx.annotation.NonNull;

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
}
