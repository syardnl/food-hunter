package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Place;
import com.google.android.gms.tasks.Task;

import org.junit.Test;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;

public class PlacesRepositoryTest {

    private static final double LAT = 3.0698;
    private static final double LNG = 101.5037;
    /** About 440 m and 560 m further north. */
    private static final double LAT_440_M = LAT + 0.00396;
    private static final double LAT_560_M = LAT + 0.00504;

    private final Queue<Runnable> waiting = new ArrayDeque<>();
    private final FakeClient client = new FakeClient();
    private final PlacesRepository repository = new PlacesRepository(client, waiting::add);

    @Test
    public void openingTheMapAgainDoesNotSearchAgain() {
        for (int i = 0; i < 5; i++) {
            search(LAT, false);
        }
        search(LAT_440_M, false);
        assertEquals(1, client.requests);
    }

    @Test
    public void refreshOrMovingFarSearchesAgain() {
        search(LAT, false);
        search(LAT, true);
        assertEquals(2, client.requests);
        search(LAT_560_M, false);
        assertEquals(3, client.requests);
        search(LAT_560_M, false);
        assertEquals(3, client.requests);
    }

    @Test
    public void refreshDuringASearchDoesNotSendASecondRequest() {
        Task<PlacesResult> first = repository.searchNearby(LAT, LNG, false);
        assertSame(first, repository.searchNearby(LAT, LNG, true));
        runWaiting();
        assertEquals(1, client.requests);
    }

    @Test
    public void failureReturnsTheLastAnswerMarkedAsOld() {
        PlacesResult fresh = search(LAT, false).getResult();
        assertNull(fresh.problem);
        assertEquals(1, fresh.places.size());

        client.problem = PlacesException.Reason.NETWORK;
        PlacesResult old = search(LAT, true).getResult();
        assertEquals(PlacesException.Reason.NETWORK, old.problem);
        assertEquals(1, old.places.size());
        assertEquals(fresh.fetchedAt, old.fetchedAt);
    }

    @Test
    public void failureWithoutASavedAnswerFailsAndDoesNotRetryByItself() {
        client.problem = PlacesException.Reason.DAILY_LIMIT;
        Task<PlacesResult> failed = search(LAT, false);
        assertEquals(PlacesException.Reason.DAILY_LIMIT,
                ((PlacesException) failed.getException()).reason);
        search(LAT_440_M, false);
        assertEquals(1, client.requests);

        client.problem = null;
        assertNull(search(LAT, true).getResult().problem);
    }

    @Test
    public void detailsOnlyCostARequestForUnknownPlaces() {
        search(LAT, false);
        assertEquals("A", repository.fetchDetails("a").getResult().name);
        assertEquals(0, client.detailRequests);

        Task<Place> unknown = repository.fetchDetails("b");
        runWaiting();
        assertEquals("B", unknown.getResult().name);
        repository.fetchDetails("b");
        runWaiting();
        assertEquals(1, client.detailRequests);
    }

    @Test
    public void nameSearchAddsPlacesOnceAndRepeatsCostNothing() {
        search(LAT, false);
        Task<Boolean> first = repository.searchByName("  Teh   O Beng ", LAT, LNG, 3000);
        runWaiting();
        assertEquals(Boolean.TRUE, first.getResult());
        assertEquals(1, client.textRequests);
        // The same words in the same area, and words that are too short, send nothing.
        repository.searchByName("teh o beng", LAT, LNG, 3000);
        repository.searchByName("te", LAT, LNG, 3000);
        runWaiting();
        assertEquals(1, client.textRequests);
        List<Place> all = repository.withFoundByName(search(LAT, false).getResult().places);
        assertEquals(2, all.size());
        assertEquals("Teh O Beng", all.get(1).name);
    }

    private Task<PlacesResult> search(double latitude, boolean refresh) {
        Task<PlacesResult> task = repository.searchNearby(latitude, LNG, refresh);
        runWaiting();
        return task;
    }

    private void runWaiting() {
        while (!waiting.isEmpty()) {
            waiting.remove().run();
        }
    }

    private static class FakeClient extends GooglePlacesClient {

        int requests;
        int detailRequests;
        int textRequests;

        @NonNull
        @Override
        String searchText(@NonNull String words, double latitude, double longitude,
                double radiusMetres) {
            textRequests++;
            return "{\"places\":[{\"id\":\"t\",\"displayName\":{\"text\":\"Teh O Beng\"},"
                    + "\"location\":{\"latitude\":3.07,\"longitude\":101.5},"
                    + "\"types\":[\"restaurant\"]}]}";
        }
        @Nullable
        PlacesException.Reason problem;

        @NonNull
        @Override
        String nearby(double latitude, double longitude, double radiusMetres)
                throws PlacesException {
            requests++;
            if (problem != null) {
                throw new PlacesException(problem);
            }
            return "{\"places\":[{\"id\":\"a\",\"displayName\":{\"text\":\"A\"},"
                    + "\"location\":{\"latitude\":3.07,\"longitude\":101.5}}]}";
        }

        @NonNull
        @Override
        String details(@NonNull String placeId) {
            detailRequests++;
            return "{\"id\":\"" + placeId + "\",\"displayName\":{\"text\":\"B\"},"
                    + "\"location\":{\"latitude\":3.07,\"longitude\":101.5}}";
        }
    }
}
