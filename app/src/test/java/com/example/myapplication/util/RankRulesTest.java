package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.model.HunterRank;
import com.example.myapplication.model.PetStage;

import org.junit.Test;

public class RankRulesTest {

    @Test
    public void pointsMapToRankAndStage() {
        assertRules(0, HunterRank.HUNTER, PetStage.BABY_NASI);
        assertRules(99, HunterRank.HUNTER, PetStage.BABY_NASI);
        assertRules(100, HunterRank.PRO_HUNTER, PetStage.HUNTER_NASI);
        assertRules(499, HunterRank.PRO_HUNTER, PetStage.HUNTER_NASI);
        assertRules(500, HunterRank.LEGEND, PetStage.LEGEND_NASI);
        assertRules(10_000, HunterRank.LEGEND, PetStage.LEGEND_NASI);
    }

    private static void assertRules(int points, HunterRank rank, PetStage stage) {
        assertEquals(rank, RankRules.rankFor(points));
        assertEquals(stage, RankRules.petStageFor(points));
    }
}
