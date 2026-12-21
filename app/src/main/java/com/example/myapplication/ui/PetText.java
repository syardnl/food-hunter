package com.example.myapplication.ui;

import android.content.Context;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.example.myapplication.R;
import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.HunterRank;
import com.example.myapplication.model.PetMood;
import com.example.myapplication.model.PetStage;
import com.example.myapplication.model.PetState;
import com.example.myapplication.util.PetCalculator;
import com.google.firebase.Timestamp;

/** Words, picture and current stats of Si Nasi. */
public final class PetText {

    private PetText() {
    }

    /** What Si Nasi's stored stats have become by now. */
    @NonNull
    public static PetCalculator.Result now(@NonNull HunterProfile profile) {
        PetState pet = profile.getPet() == null ? new PetState() : profile.getPet();
        return PetCalculator.calculate(pet.getFullnessAtUpdate(), pet.getEnergyAtUpdate(),
                pet.getHappinessAtUpdate(), millis(pet.getStatsUpdatedAt()),
                millis(pet.getLastFedAt()), System.currentTimeMillis());
    }

    @StringRes
    public static int mood(@NonNull PetMood mood) {
        switch (mood) {
            case WEAK:
                return R.string.mood_weak;
            case HUNGRY:
                return R.string.mood_hungry;
            default:
                return R.string.mood_happy;
        }
    }

    @StringRes
    public static int rank(@NonNull HunterRank rank) {
        switch (rank) {
            case LEGEND:
                return R.string.rank_legend;
            case PRO_HUNTER:
                return R.string.rank_pro_hunter;
            default:
                return R.string.rank_hunter;
        }
    }

    /** Nine original drawings: three stages with three moods each. */
    @DrawableRes
    public static int picture(@NonNull PetStage stage, @NonNull PetMood mood) {
        switch (stage) {
            case LEGEND_NASI:
                return pick(mood, R.drawable.pet_legend_happy, R.drawable.pet_legend_hungry,
                        R.drawable.pet_legend_weak);
            case HUNTER_NASI:
                return pick(mood, R.drawable.pet_hunter_happy, R.drawable.pet_hunter_hungry,
                        R.drawable.pet_hunter_weak);
            default:
                return pick(mood, R.drawable.pet_baby_happy, R.drawable.pet_baby_hungry,
                        R.drawable.pet_baby_weak);
        }
    }

    private static int pick(PetMood mood, int happy, int hungry, int weak) {
        return mood == PetMood.HAPPY ? happy : mood == PetMood.HUNGRY ? hungry : weak;
    }

    /** What the picture shows, for TalkBack. */
    @NonNull
    public static String describe(@NonNull Context context, @NonNull PetStage stage,
            @NonNull PetMood mood) {
        return context.getString(R.string.pet_picture,
                context.getString(RewardText.stage(stage)), context.getString(mood(mood)));
    }

    private static long millis(Timestamp time) {
        return time == null ? 0 : time.toDate().getTime();
    }
}
