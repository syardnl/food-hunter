package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The kind of food place, for the food type filter. Read from Google's place types. */
public enum FoodKind {
    /** Also stalls and every place that is not one of the kinds below. */
    RESTAURANT,
    CAFE,
    FAST_FOOD,
    FOOD_COURT,
    BAKERY;

    private static final Set<String> CAFES = new HashSet<>(Arrays.asList("cafe", "coffee_shop",
            "tea_house", "juice_shop", "cafeteria"));
    private static final Set<String> FAST_FOOD_TYPES = new HashSet<>(Arrays.asList(
            "fast_food_restaurant", "hamburger_restaurant", "sandwich_shop"));
    private static final Set<String> BAKERIES = new HashSet<>(Arrays.asList("bakery",
            "dessert_shop", "dessert_restaurant", "ice_cream_shop", "donut_shop",
            "confectionery", "chocolate_shop", "candy_store"));

    /**
     * Google's main type decides first, then the other types in order. A place without a known
     * kind, such as a stall a user added, counts as a restaurant.
     */
    @NonNull
    public static FoodKind fromGoogle(@Nullable String primaryType, @NonNull List<String> types) {
        FoodKind kind = of(primaryType);
        for (int i = 0; kind == null && i < types.size(); i++) {
            kind = of(types.get(i));
        }
        return kind == null ? RESTAURANT : kind;
    }

    @Nullable
    private static FoodKind of(@Nullable String type) {
        if (type == null) {
            return null;
        }
        if (type.equals("food_court")) {
            return FOOD_COURT;
        }
        if (CAFES.contains(type)) {
            return CAFE;
        }
        if (FAST_FOOD_TYPES.contains(type)) {
            return FAST_FOOD;
        }
        return BAKERIES.contains(type) ? BAKERY : null;
    }
}
