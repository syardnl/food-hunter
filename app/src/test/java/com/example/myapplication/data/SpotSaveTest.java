package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.SpotDraft;

import org.junit.Test;

import java.util.Map;

public class SpotSaveTest {

    @Test
    public void unknownValuesAreSavedAsUnknown() {
        Map<String, Object> fields = SpotRepository.fields(
                new SpotDraft("A", null, null, null, HalalStatus.UNKNOWN, 3, 101), false);
        assertTrue(fields.containsKey("priceMinSen"));
        assertNull(fields.get("priceMinSen"));
        assertEquals("UNKNOWN", fields.get("halalStatus"));
        assertNull(fields.get("halalSource"));
        assertFalse(fields.containsKey("ownerId"));
    }

    @Test
    public void halalAnswersAreMarkedAsUserReported() {
        Map<String, Object> fields = SpotRepository.fields(
                new SpotDraft("A", "b", 300, 700, HalalStatus.HALAL, 3, 101), true);
        assertEquals("USER_REPORTED", fields.get("halalSource"));
        assertEquals(true, fields.get("hasPhoto"));
    }

    @Test
    public void photoChangesDecideWhetherThereIsAPhotoAfterwards() {
        assertTrue(PhotoChange.KEEP.hasPhotoAfter(true));
        assertFalse(PhotoChange.KEEP.hasPhotoAfter(false));
        assertFalse(PhotoChange.REMOVE.hasPhotoAfter(true));
        assertTrue(PhotoChange.replaceWith(new byte[1]).hasPhotoAfter(false));
    }

    @Test
    public void nothingIsAwardedYet() {
        RewardRepository rewards = new RewardRepository();
        assertEquals(0, rewards.rewardNewSpot("a").getResult().pointsAwarded);
        assertEquals(0, rewards.processReview("community_a").getResult().pointsAwarded);
    }
}
