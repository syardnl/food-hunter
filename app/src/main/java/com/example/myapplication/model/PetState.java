package com.example.myapplication.model;

import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;

/** Si Nasi's stored baseline inside {@code users/{uid}.pet}. Current stats are calculated from it. */
public class PetState {

    private int fullnessAtUpdate;
    private int energyAtUpdate;
    private int happinessAtUpdate;
    @Nullable
    private Timestamp statsUpdatedAt;
    @Nullable
    private Timestamp lastFedAt;
    @Nullable
    private String lastSnackDate;
    @Nullable
    private Timestamp lastPetAt;

    public PetState() {
        // Required by Firestore.
    }

    public int getFullnessAtUpdate() {
        return fullnessAtUpdate;
    }

    public void setFullnessAtUpdate(int fullnessAtUpdate) {
        this.fullnessAtUpdate = fullnessAtUpdate;
    }

    public int getEnergyAtUpdate() {
        return energyAtUpdate;
    }

    public void setEnergyAtUpdate(int energyAtUpdate) {
        this.energyAtUpdate = energyAtUpdate;
    }

    public int getHappinessAtUpdate() {
        return happinessAtUpdate;
    }

    public void setHappinessAtUpdate(int happinessAtUpdate) {
        this.happinessAtUpdate = happinessAtUpdate;
    }

    @Nullable
    public Timestamp getStatsUpdatedAt() {
        return statsUpdatedAt;
    }

    public void setStatsUpdatedAt(@Nullable Timestamp statsUpdatedAt) {
        this.statsUpdatedAt = statsUpdatedAt;
    }

    @Nullable
    public Timestamp getLastFedAt() {
        return lastFedAt;
    }

    public void setLastFedAt(@Nullable Timestamp lastFedAt) {
        this.lastFedAt = lastFedAt;
    }

    @Nullable
    public String getLastSnackDate() {
        return lastSnackDate;
    }

    public void setLastSnackDate(@Nullable String lastSnackDate) {
        this.lastSnackDate = lastSnackDate;
    }

    @Nullable
    public Timestamp getLastPetAt() {
        return lastPetAt;
    }

    public void setLastPetAt(@Nullable Timestamp lastPetAt) {
        this.lastPetAt = lastPetAt;
    }
}
