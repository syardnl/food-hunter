package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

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

    @Test
    public void progressLeadsToTheNextStage() {
        assertEquals(100, RankRules.pointsToNextStage(0));
        assertEquals(1, RankRules.pointsToNextStage(99));
        assertEquals(400, RankRules.pointsToNextStage(100));
        assertEquals(1, RankRules.pointsToNextStage(499));
        assertEquals(0, RankRules.pointsToNextStage(500));
        assertEquals(0, RankRules.pointsToNextStage(10_000));
        assertEquals(PetStage.HUNTER_NASI, RankRules.nextStage(PetStage.BABY_NASI));
        assertEquals(PetStage.LEGEND_NASI, RankRules.nextStage(PetStage.HUNTER_NASI));
        assertNull(RankRules.nextStage(PetStage.LEGEND_NASI));
    }

    private static void assertRules(int points, HunterRank rank, PetStage stage) {
        assertEquals(rank, RankRules.rankFor(points));
        assertEquals(stage, RankRules.petStageFor(points));
    }
}
