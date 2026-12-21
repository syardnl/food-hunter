package com.example.myapplication.data;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Lets a test wait for a repository call to finish. */
final class AwaitCallback<T> implements ResultCallback<T> {

    private final CountDownLatch done = new CountDownLatch(1);
    private T result;
    private AuthError error;

    @Override
    public void onSuccess(T result) {
        this.result = result;
        done.countDown();
    }

    @Override
    public void onError(@NonNull AuthError error) {
        this.error = error;
        done.countDown();
    }

    T result() throws InterruptedException {
        assertTrue("Timed out", done.await(20, TimeUnit.SECONDS));
        assertNull("Unexpected error", error);
        return result;
    }

    AuthError error() throws InterruptedException {
        assertTrue("Timed out", done.await(20, TimeUnit.SECONDS));
        return error;
    }
}
