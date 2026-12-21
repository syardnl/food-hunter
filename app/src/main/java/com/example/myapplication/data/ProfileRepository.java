package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.HunterRank;
import com.example.myapplication.util.AccountInput;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Creates the private and public profile of a new user. */
public class ProfileRepository {

    private final FirebaseFirestore firestore;

    public ProfileRepository() {
        this(FirebaseFirestore.getInstance());
    }

    @VisibleForTesting
    ProfileRepository(@NonNull FirebaseFirestore firestore) {
        this.firestore = firestore;
    }

    /**
     * Creates both profile documents if the user has none. An existing profile is never changed, so
     * this is safe to call after every sign-in. The security rules enforce the same.
     */
    @NonNull
    public Task<Void> ensureProfile(@NonNull String uid, @Nullable String name) {
        DocumentReference user = firestore.collection("users").document(uid);
        DocumentReference publicProfile = firestore.collection("publicProfiles").document(uid);
        String displayName = AccountInput.displayNameOrDefault(name);
        return firestore.runTransaction(transaction -> {
            if (!transaction.get(user).exists()) {
                transaction.set(user, startingUser(displayName));
                transaction.set(publicProfile, startingPublicProfile(displayName));
            }
            return null;
        });
    }

    /** Reads the private profile once. Without internet this is the copy on the phone. */
    @NonNull
    public Task<HunterProfile> loadProfile(@NonNull String uid) {
        return firestore.collection("users").document(uid).get().onSuccessTask(document -> {
            HunterProfile profile = document.toObject(HunterProfile.class);
            return profile == null ? Tasks.forException(noProfile()) : Tasks.forResult(profile);
        });
    }

    private static FirebaseFirestoreException noProfile() {
        return new FirebaseFirestoreException("No profile",
                FirebaseFirestoreException.Code.NOT_FOUND);
    }

    /** Reports the private profile now and after every change. */
    @NonNull
    public ListenerRegistration observeProfile(@NonNull String uid,
            @NonNull Consumer<HunterProfile> onProfile, @NonNull Consumer<Exception> onProblem) {
        return firestore.collection("users").document(uid)
                .addSnapshotListener((document, problem) -> {
                    HunterProfile profile =
                            document == null ? null : document.toObject(HunterProfile.class);
                    if (profile != null) {
                        onProfile.accept(profile);
                    } else {
                        onProblem.accept(problem != null ? problem
                                : document.getMetadata().isFromCache() ? Confirmed.offline()
                                : noProfile());
                    }
                });
    }

    /** Must match startingUser() in firestore.rules exactly. */
    @NonNull
    static Map<String, Object> startingUser(@NonNull String displayName) {
        Map<String, Object> pet = new HashMap<>();
        pet.put("fullnessAtUpdate", 100);
        pet.put("energyAtUpdate", 100);
        pet.put("happinessAtUpdate", 100);
        pet.put("statsUpdatedAt", FieldValue.serverTimestamp());
        pet.put("lastFedAt", FieldValue.serverTimestamp());
        pet.put("lastSnackDate", null);
        pet.put("lastPetAt", null);

        Map<String, Object> preferences = new HashMap<>();
        preferences.put("petReminder", false);
        preferences.put("nearbyFavouriteAlert", false);
        preferences.put("reviewAlert", false);

        Map<String, Object> user = new HashMap<>();
        user.put("displayName", displayName);
        user.put("avatarKey", null);
        user.put("createdAt", FieldValue.serverTimestamp());
        user.put("updatedAt", FieldValue.serverTimestamp());
        user.put("totalPoints", 0);
        user.put("weekKey", null);
        user.put("weeklyPoints", 0);
        user.put("monthKey", null);
        user.put("monthlyPoints", 0);
        user.put("lastActiveLocalDate", null);
        user.put("currentStreak", 0);
        user.put("pet", pet);
        user.put("preferences", preferences);
        return user;
    }

    @NonNull
    static Map<String, Object> startingPublicProfile(@NonNull String displayName) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("displayName", displayName);
        profile.put("avatarKey", null);
        profile.put("totalPoints", 0);
        profile.put("rankKey", HunterRank.HUNTER.name());
        return profile;
    }
}
