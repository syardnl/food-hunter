package com.example.myapplication.ui;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.example.myapplication.R;
import com.example.myapplication.util.GameRules.Badge;

/** Names, explanations and pictures of the badges. */
public final class GameText {

    private GameText() {
    }

    @StringRes
    public static int name(@NonNull Badge badge) {
        switch (badge) {
            case FIRST_BITE:
                return R.string.badge_first_bite;
            case PRO_HUNTER:
                return R.string.badge_pro_hunter;
            case LEGEND:
                return R.string.badge_legend;
            case ON_FIRE:
                return R.string.badge_on_fire;
            case WEEK_WARRIOR:
                return R.string.badge_week_warrior;
            case BUSY_WEEK:
                return R.string.badge_busy_week;
            case MONTH_STAR:
                return R.string.badge_month_star;
            default:
                return R.string.badge_level_five;
        }
    }

    @StringRes
    public static int how(@NonNull Badge badge) {
        switch (badge) {
            case FIRST_BITE:
                return R.string.badge_first_bite_how;
            case PRO_HUNTER:
                return R.string.badge_pro_hunter_how;
            case LEGEND:
                return R.string.badge_legend_how;
            case ON_FIRE:
                return R.string.badge_on_fire_how;
            case WEEK_WARRIOR:
                return R.string.badge_week_warrior_how;
            case BUSY_WEEK:
                return R.string.badge_busy_week_how;
            case MONTH_STAR:
                return R.string.badge_month_star_how;
            default:
                return R.string.badge_level_five_how;
        }
    }

    @DrawableRes
    public static int icon(@NonNull Badge badge) {
        switch (badge) {
            case FIRST_BITE:
                return R.drawable.ic_pet;
            case PRO_HUNTER:
                return R.drawable.ic_star;
            case LEGEND:
                return R.drawable.ic_crown;
            case ON_FIRE:
                return R.drawable.ic_streak;
            case WEEK_WARRIOR:
                return R.drawable.ic_bolt;
            case BUSY_WEEK:
                return R.drawable.ic_calendar;
            case MONTH_STAR:
                return R.drawable.ic_medal;
            default:
                return R.drawable.ic_trophy;
        }
    }
}
