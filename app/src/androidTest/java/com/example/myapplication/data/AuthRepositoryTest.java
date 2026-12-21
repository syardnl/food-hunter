package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.gms.tasks.Tasks;
import com.example.myapplication.model.HunterProfile;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.TimeUnit;

/** Needs the Auth and Firestore emulators (README.md). Never reaches a real project. */
@RunWith(AndroidJUnit4.class)
public class AuthRepositoryTest {

    private static final String PASSWORD = "correct-horse";

    private final String email = "user" + System.nanoTime() + "@example.com";
    private FirebaseApp app;
    private FirebaseFirestore firestore;
    private AuthRepository repository;

    @Before
    public void connectToEmulator() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        app = FirebaseApp.initializeApp(context, new FirebaseOptions.Builder()
                .setProjectId("demo-food-hunter")
                .setApplicationId("1:1:android:1")
                .setApiKey("emulator-only")
                .build(), "auth-test-" + System.nanoTime());
        FirebaseAuth auth = FirebaseAuth.getInstance(app);
        auth.useEmulator("10.0.2.2", 9099);
        firestore = FirebaseFirestore.getInstance(app);
        firestore.useEmulator("10.0.2.2", 8080);
        repository = new AuthRepository(context, auth, new ProfileRepository(firestore));
    }

    @After
    public void disconnect() throws Exception {
        repository.signOut();
        Tasks.await(firestore.terminate(), 10, TimeUnit.SECONDS);
        app.delete();
    }

    @Test
    public void registerSignOutAndSignInAgain() throws Exception {
        AwaitCallback<FirebaseUser> registered = new AwaitCallback<>();
        repository.register("Hunter A", email, PASSWORD, registered);
        assertEquals("Hunter A", registered.result().getDisplayName());
        assertTrue(repository.isSignedIn());

        repository.signOut();
        assertFalse(repository.isSignedIn());

        AwaitCallback<FirebaseUser> signedIn = new AwaitCallback<>();
        repository.signInWithEmail(email, PASSWORD, signedIn);
        assertEquals(registered.result().getUid(), signedIn.result().getUid());
    }

    @Test
    public void profileIsCreatedOnceWithStartingValues() throws Exception {
        AwaitCallback<FirebaseUser> registered = new AwaitCallback<>();
        repository.register("Hunter A", email, PASSWORD, registered);
        String uid = registered.result().getUid();
        HunterProfile first = readProfile(uid);
        assertEquals("Hunter A", first.getDisplayName());
        assertEquals(0, first.getTotalPoints());
        assertEquals(0, first.getCurrentStreak());
        assertEquals(100, first.getPet().getFullnessAtUpdate());
        assertEquals(100, first.getPet().getEnergyAtUpdate());
        assertEquals(100, first.getPet().getHappinessAtUpdate());

        repository.signOut();
        AwaitCallback<FirebaseUser> signedIn = new AwaitCallback<>();
        repository.signInWithEmail(email, PASSWORD, signedIn);
        signedIn.result();
        assertEquals(first.getCreatedAt(), readProfile(uid).getCreatedAt());

        DocumentSnapshot publicProfile = Tasks.await(firestore.document("publicProfiles/" + uid)
                .get(Source.SERVER), 20, TimeUnit.SECONDS);
        assertEquals("HUNTER", publicProfile.getString("rankKey"));
    }

    private HunterProfile readProfile(String uid) throws Exception {
        return Tasks.await(firestore.document("users/" + uid).get(Source.SERVER), 20,
                TimeUnit.SECONDS).toObject(HunterProfile.class);
    }

    @Test
    public void wrongPasswordAndDuplicateEmailGiveReadableErrors() throws Exception {
        AwaitCallback<FirebaseUser> registered = new AwaitCallback<>();
        repository.register("Hunter A", email, PASSWORD, registered);
        registered.result();
        repository.signOut();

        AwaitCallback<FirebaseUser> wrongPassword = new AwaitCallback<>();
        repository.signInWithEmail(email, "wrong-password", wrongPassword);
        assertEquals(AuthError.WRONG_CREDENTIALS, wrongPassword.error());
        assertNull(repository.getCurrentUser());

        AwaitCallback<FirebaseUser> duplicate = new AwaitCallback<>();
        repository.register("Hunter B", email, PASSWORD, duplicate);
        assertEquals(AuthError.EMAIL_IN_USE, duplicate.error());
    }

    @Test
    public void resetEmailLooksTheSameForKnownAndUnknownAccounts() throws Exception {
        AwaitCallback<FirebaseUser> registered = new AwaitCallback<>();
        repository.register("Hunter A", email, PASSWORD, registered);
        registered.result();

        AwaitCallback<Void> reset = new AwaitCallback<>();
        repository.sendPasswordReset(email, reset);
        assertNull(reset.result());

        AwaitCallback<Void> unknown = new AwaitCallback<>();
        repository.sendPasswordReset("nobody-" + email, unknown);
        assertNull(unknown.result());
    }
}
