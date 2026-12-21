package com.example.myapplication.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.util.CustomClassMapper;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.concurrent.TimeUnit;

/**
 * Writes each model to the Firestore emulator and reads it back (step 2.2). Needs the emulator from
 * step 3.1 on port 8080 of the computer. The "demo-" project ID can never reach a real project.
 */
@RunWith(AndroidJUnit4.class)
public class FirestoreModelRoundTripTest {

    private FirebaseApp app;
    private FirebaseFirestore firestore;

    @Before
    public void connectToEmulator() {
        FirebaseOptions options = new FirebaseOptions.Builder()
                .setProjectId("demo-food-hunter")
                .setApplicationId("1:1:android:1")
                .setApiKey("emulator-only")
                .build();
        app = FirebaseApp.initializeApp(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), options,
                "model-round-trip-" + System.nanoTime());
        firestore = FirebaseFirestore.getInstance(app);
        firestore.useEmulator("10.0.2.2", 8080);
    }

    @After
    public void disconnect() throws Exception {
        Tasks.await(firestore.terminate(), 10, TimeUnit.SECONDS);
        app.delete();
    }

    @Test
    public void everyModelSurvivesARoundTrip() throws Exception {
        assertRoundTrip(ModelSamples.spot());
        assertRoundTrip(ModelSamples.spotMeta());
        assertRoundTrip(ModelSamples.review());
        assertRoundTrip(ModelSamples.hunterProfile());
        assertRoundTrip(ModelSamples.checkIn());
        assertRoundTrip(ModelSamples.pointEvent());
    }

    private void assertRoundTrip(Object model) throws Exception {
        DocumentReference document = firestore.collection("modelRoundTrip").document();
        Tasks.await(document.set(model), 20, TimeUnit.SECONDS);
        DocumentSnapshot snapshot =
                Tasks.await(document.get(Source.SERVER), 20, TimeUnit.SECONDS);
        Object readBack = snapshot.toObject(model.getClass());
        assertNotNull(readBack);
        assertEquals(CustomClassMapper.convertToPlainJavaTypes(model),
                CustomClassMapper.convertToPlainJavaTypes(readBack));
    }
}
