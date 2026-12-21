package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.R;

import org.junit.Test;

import java.util.Collections;

public class SpotInputTest {

    @Test
    public void pricesBecomeWholeSen() {
        SpotInput.Result result = prices("3.50", "7");
        assertTrue(result.isValid());
        assertEquals(Integer.valueOf(350), result.priceMinSen);
        assertEquals(Integer.valueOf(700), result.priceMaxSen);
        assertEquals(Integer.valueOf(29), prices("0.29", "").priceMinSen);
        assertEquals(Integer.valueOf(550), prices("5,5", "").priceMinSen);
        assertEquals(Integer.valueOf(50), prices(".5", "5.").priceMinSen);
        assertNull(prices("", "7").priceMinSen);
    }

    @Test
    public void wrongPricesAreMarkedOnTheRightField() {
        assertEquals(R.string.error_price_format, prices("-1", "5").priceMinError);
        assertEquals(R.string.error_price_format, prices("5", "5.123").priceMaxError);
        assertEquals(R.string.error_price_format, prices(".", "").priceMinError);
        assertEquals(R.string.error_price_format, prices("99999999999", "").priceMinError);
        assertEquals(R.string.error_price_too_high, prices("1000.01", "").priceMinError);
        assertTrue(prices("0", "1000").isValid());
        assertEquals(R.string.error_price_order, prices("10", "5").priceMaxError);
        assertEquals(R.string.error_price_missing, prices(" ", "").priceMinError);
    }

    @Test
    public void unknownPriceIgnoresThePriceFields() {
        SpotInput.Result result = SpotInput.check("A", "", true, "-1", "x", true);
        assertTrue(result.isValid());
        assertNull(result.priceMinSen);
        assertNull(result.priceMaxSen);
    }

    @Test
    public void nameDescriptionAndLocationAreChecked() {
        assertTrue(SpotInput.check(letters(80), letters(500), true, "", "", true).isValid());
        assertEquals(R.string.error_spot_name,
                SpotInput.check("", "", true, "", "", true).nameError);
        assertEquals(R.string.error_spot_name,
                SpotInput.check(letters(81), "", true, "", "", true).nameError);
        assertEquals(R.string.error_spot_description,
                SpotInput.check("A", letters(501), true, "", "", true).descriptionError);
        SpotInput.Result noLocation = SpotInput.check("A", "", true, "", "", false);
        assertEquals(R.string.error_location_missing, noLocation.locationError);
        assertFalse(noLocation.isValid());
    }

    private static SpotInput.Result prices(String min, String max) {
        return SpotInput.check("Warung", "", false, min, max, true);
    }

    private static String letters(int count) {
        return String.join("", Collections.nCopies(count, "a"));
    }
}
