package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.myapplication.data.RewardRepository.Result;
import com.example.myapplication.model.PetStage;

import org.junit.Test;

public class EvolutionTest {

    @Test
    public void onlyTheRewardThatCrossesALimitReportsIt() {
        assertNull(Result.evolution(85, 95));
        assertEquals(PetStage.HUNTER_NASI, Result.evolution(95, 105));
        assertNull(Result.evolution(105, 115));
        assertEquals(PetStage.HUNTER_NASI, Result.evolution(80, 100));
        assertEquals(PetStage.LEGEND_NASI, Result.evolution(499, 504));
        assertNull(Result.evolution(500, 500));
    }
}
