package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/** Needs the Auth and Firestore emulators (README.md). Never reaches a real project. */
@RunWith(AndroidJUnit4.class)
public class SpotRepositoryTest {

    private static final double LNG = 101.5;
    private static final double DEGREES_PER_METRE = 1 / 111_194.9;

    /** A different place for every run, so spots of earlier runs do not count. */
    private final double latitude = (System.nanoTime() % 6000) / 100.0;
    private FirebaseApp app;
    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    @Before
    public void connectToEmulator() throws Exception {
        app = FirebaseApp.initializeApp(
                InstrumentationRegistry.getInstrumentation().getTargetContext(),
                new FirebaseOptions.Builder().setProjectId("demo-food-hunter")
                        .setApplicationId("1:1:android:1").setApiKey("emulator-only").build(),
                "spot-test-" + System.nanoTime());
        auth = FirebaseAuth.getInstance(app);
        auth.useEmulator("10.0.2.2", 9099);
        firestore = FirebaseFirestore.getInstance(app);
        firestore.useEmulator("10.0.2.2", 8080);
        Tasks.await(auth.createUserWithEmailAndPassword(
                "spot" + System.nanoTime() + "@example.com", "correct-horse"));
    }

    @After
    public void disconnect() throws Exception {
        auth.signOut();
        Tasks.await(firestore.terminate(), 10, TimeUnit.SECONDS);
        app.delete();
    }

    @Test
    public void onlyActiveSpotsWithinThreeKilometresAreFound() throws Exception {
        addSpot("far inside", 2_900);
        addSpot("near", 500);
        addSpot("outside", 3_100);
        DocumentReference deleted = addSpot("deleted", 200);
        Tasks.await(deleted.update("status", "DELETED", "updatedAt",
                FieldValue.serverTimestamp()));

        List<String> names = new ArrayList<>();
        for (CommunitySpot found : SpotRepository.nearby(
                Tasks.await(new SpotRepository(firestore, null).queryCommunity(latitude, 3_000)),
                latitude, LNG)) {
            names.add(found.spot.getName());
        }
        assertEquals(Arrays.asList("near", "far inside"), names);
    }

    private DocumentReference addSpot(String name, double metresNorth) throws Exception {
        Map<String, Object> spot = new HashMap<>();
        spot.put("ownerId", auth.getUid());
        spot.put("name", name);
        spot.put("location", new GeoPoint(latitude + metresNorth * DEGREES_PER_METRE, LNG));
        spot.put("halalStatus", "UNKNOWN");
        spot.put("status", "ACTIVE");
        spot.put("createdAt", FieldValue.serverTimestamp());
        spot.put("updatedAt", FieldValue.serverTimestamp());
        return Tasks.await(firestore.collection("spots").add(spot));
    }
}
