package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.myapplication.R;

import java.math.BigDecimal;

/** Checks what people type into the spot form. firestore.rules has the same limits. */
public final class SpotInput {

    public static final int MAX_NAME_LENGTH = 80;
    public static final int MAX_DESCRIPTION_LENGTH = 500;
    public static final int MAX_PRICE_SEN = 100_000;

    /** What is wrong with each field; 0 means nothing. */
    public static final class Result {

        @StringRes
        public int nameError;
        @StringRes
        public int descriptionError;
        @StringRes
        public int priceMinError;
        @StringRes
        public int priceMaxError;
        @StringRes
        public int locationError;
        @Nullable
        public Integer priceMinSen;
        @Nullable
        public Integer priceMaxSen;

        public boolean isValid() {
            return nameError == 0 && descriptionError == 0 && priceMinError == 0
                    && priceMaxError == 0 && locationError == 0;
        }
    }

    private SpotInput() {
    }

    /** @param name and description must already be cleaned with AccountInput */
    @NonNull
    public static Result check(@NonNull String name, @NonNull String description,
            boolean priceUnknown, @NonNull String priceMin, @NonNull String priceMax,
            boolean hasLocation) {
        Result result = new Result();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            result.nameError = R.string.error_spot_name;
        }
        if (description.length() > MAX_DESCRIPTION_LENGTH) {
            result.descriptionError = R.string.error_spot_description;
        }
        if (!hasLocation) {
            result.locationError = R.string.error_location_missing;
        }
        if (!priceUnknown) {
            checkPrices(result, priceMin.trim(), priceMax.trim());
        }
        return result;
    }

    /** One of the two prices may stay empty: "from RM5" and "up to RM5" are useful answers. */
    private static void checkPrices(Result result, String min, String max) {
        if (min.isEmpty() && max.isEmpty()) {
            result.priceMinError = R.string.error_price_missing;
            return;
        }
        result.priceMinError = priceError(min);
        result.priceMaxError = priceError(max);
        if (result.priceMinError != 0 || result.priceMaxError != 0) {
            return;
        }
        result.priceMinSen = toSen(min);
        result.priceMaxSen = toSen(max);
        if (!PriceRules.isValidRange(result.priceMinSen, result.priceMaxSen)) {
            result.priceMaxError = R.string.error_price_order;
        }
    }

    @StringRes
    private static int priceError(String text) {
        if (text.isEmpty()) {
            return 0;
        }
        // Some keyboards type a comma. At most 7 digits, so the number always fits.
        if (!text.matches("\\d{1,7}([.,]\\d{0,2})?|[.,]\\d{1,2}")) {
            return R.string.error_price_format;
        }
        return toSen(text) > MAX_PRICE_SEN ? R.string.error_price_too_high : 0;
    }

    @Nullable
    private static Integer toSen(String text) {
        return text.isEmpty() ? null
                : new BigDecimal(text.replace(',', '.')).movePointRight(2).intValueExact();
    }
}
