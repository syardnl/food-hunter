package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.R;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.Place;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotMeta;
import com.example.myapplication.ui.ErrorText;

import org.junit.Test;

public class SpotRepositoryKeyTest {

    @Test
    public void invalidKeysAreUnavailableWithoutAnyRequest() {
        SpotRepository repository = new SpotRepository(null, null);
        for (String key : new String[]{null, "", "google_abc", "community_", "community_a/b"}) {
            Exception problem = repository.loadByKey(key).getException();
            assertTrue(String.valueOf(key), problem instanceof SpotUnavailableException);
            assertEquals(R.string.spot_unavailable, ErrorText.of(problem));
        }
    }

    @Test
    public void ratingsThatFailedToLoadAreNotShownAsNone() {
        SpotItem place = SpotItem.fromGeoapify("geoapify_a",
                new Place("a", "A", 3, 101, null, null, HalalStatus.UNKNOWN), null, Double.NaN);
        assertEquals(SpotItem.UNKNOWN_COUNT, place.withUnknownRatings().getRatingCount());
        SpotMeta meta = new SpotMeta();
        meta.setRatingSum(9);
        meta.setRatingCount(2);
        assertEquals(4.5, place.withMeta(meta).getAverageRating(), 0);
        assertEquals(0, place.withMeta(null).getRatingCount());
    }
}
