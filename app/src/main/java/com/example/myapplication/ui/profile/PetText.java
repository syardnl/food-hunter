package com.example.myapplication.ui.profile;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.example.myapplication.R;
import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.HunterRank;
import com.example.myapplication.model.PetMood;
import com.example.myapplication.model.PetState;
import com.example.myapplication.util.PetCalculator;
import com.google.firebase.Timestamp;

/** Words and current stats for the profile and pet screens. */
final class PetText {

    private PetText() {
    }

    /** What Si Nasi's stored stats have become by now. */
    @NonNull
    static PetCalculator.Result now(@NonNull HunterProfile profile) {
        PetState pet = profile.getPet() == null ? new PetState() : profile.getPet();
        return PetCalculator.calculate(pet.getFullnessAtUpdate(), pet.getEnergyAtUpdate(),
                pet.getHappinessAtUpdate(), millis(pet.getStatsUpdatedAt()),
                millis(pet.getLastFedAt()), System.currentTimeMillis());
    }

    @StringRes
    static int mood(@NonNull PetMood mood) {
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
    static int rank(@NonNull HunterRank rank) {
        switch (rank) {
            case LEGEND:
                return R.string.rank_legend;
            case PRO_HUNTER:
                return R.string.rank_pro_hunter;
            default:
                return R.string.rank_hunter;
        }
    }

    private static long millis(Timestamp time) {
        return time == null ? 0 : time.toDate().getTime();
    }
}
