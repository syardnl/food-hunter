package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.annotation.WorkerThread;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.Calendar;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Keeps every phone together inside Google's free monthly usage, so nobody is billed. Before a
 * Google request, a phone must hold a ticket. Tickets are taken from a shared monthly count in
 * Firestore, ten at a time, and the security rules refuse any count above the limit. If the
 * count cannot be read, for example offline, no request is made.
 */
public final class GoogleBudget {

    /** Billed separately by Google; each has its own free monthly amount. */
    public enum Kind {
        /** Nearby Search Pro: 5,000 free a month. */
        NEARBY("nearby", 4_500),
        /** Text Search Pro: 5,000 free a month. */
        TEXT("text", 4_500),
        /** Place Details Pro: 5,000 free a month. */
        DETAILS("details", 4_500),
        /** Place Details Photos (Enterprise): 1,000 free a month. */
        PHOTO("photo", 900);

        final String field;
        /** About 10% below Google's free amount, for tests and other use of the same account. */
        final long limit;

        Kind(String field, long limit) {
            this.field = field;
            this.limit = limit;
        }
    }

    /** Tickets taken at once. Must match the rules. */
    @VisibleForTesting
    static final long BLOCK = 10;
    private static final long TIMEOUT_SECONDS = 15;
    /** Google's free amounts restart at midnight Pacific time on the 1st. */
    private static final TimeZone GOOGLE_BILLING_ZONE = TimeZone.getTimeZone("America/Los_Angeles");

    private static final Map<Kind, Long> tickets = new EnumMap<>(Kind.class);
    private static String ticketMonth = "";

    private GoogleBudget() {
    }

    /**
     * Uses one ticket, taking a new block from Firestore if needed.
     *
     * @throws PlacesException with DAILY_LIMIT if this month's free amount is used up, or
     *         NETWORK if the shared count could not be checked
     */
    @WorkerThread
    static void spend(@NonNull Kind kind) throws PlacesException {
        String month = monthKey(System.currentTimeMillis());
        synchronized (tickets) {
            if (!month.equals(ticketMonth)) {
                tickets.clear(); // Tickets of last month are not valid any more.
                ticketMonth = month;
            }
            Long left = tickets.get(kind);
            if (left != null && left > 0) {
                tickets.put(kind, left - 1);
                return;
            }
            long taken = takeBlock(month, kind);
            tickets.put(kind, taken - 1);
        }
    }

    /** Returns how many tickets were taken, at least 1. */
    @WorkerThread
    private static long takeBlock(String month, Kind kind) throws PlacesException {
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        DocumentReference usage = firestore.collection("googleUsage").document(month);
        try {
            Long taken = Tasks.await(firestore.runTransaction(transaction -> {
                DocumentSnapshot snapshot = transaction.get(usage);
                Long used = snapshot.getLong(kind.field);
                long block = blockSize(used == null ? 0 : used, kind.limit);
                if (block > 0) {
                    Map<String, Object> change = new HashMap<>();
                    change.put(kind.field, (used == null ? 0 : used) + block);
                    transaction.set(usage, change, SetOptions.merge());
                }
                return block;
            }), TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (taken == null || taken <= 0) {
                throw new PlacesException(PlacesException.Reason.DAILY_LIMIT);
            }
            return taken;
        } catch (ExecutionException | TimeoutException e) {
            // Also when the rules refuse a count above the limit.
            throw new PlacesException(PlacesException.Reason.NETWORK);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PlacesException(PlacesException.Reason.NETWORK);
        }
    }

    /** How many tickets may still be taken: a full block, the rest, or none. */
    @VisibleForTesting
    static long blockSize(long used, long limit) {
        return Math.max(0, Math.min(BLOCK, limit - used));
    }

    /** Such as "2026-12", in Google's billing time zone. */
    @NonNull
    @VisibleForTesting
    static String monthKey(long epochMillis) {
        Calendar calendar = Calendar.getInstance(GOOGLE_BILLING_ZONE, Locale.ROOT);
        calendar.setTimeInMillis(epochMillis);
        return String.format(Locale.ROOT, "%04d-%02d", calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1);
    }
}
