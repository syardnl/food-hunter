package com.example.myapplication.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.Review;
import com.example.myapplication.model.ReviewItem;
import com.google.firebase.Timestamp;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class ReviewWatcherTest {

    private static ReviewItem review(String author, long createdSeconds, long updatedSeconds) {
        Review review = new Review();
        review.setAuthorId(author);
        review.setCreatedAt(new Timestamp(createdSeconds, 0));
        review.setUpdatedAt(new Timestamp(updatedSeconds, 0));
        return new ReviewItem(review, author);
    }

    @Test
    public void onlyLaterReviewsByOthersAreNew() {
        ReviewItem later = review("b", 101, 101);
        List<ReviewItem> items = Arrays.asList(later, review("owner", 102, 102),
                review("c", 100, 100), review("d", 50, 50));
        List<ReviewItem> found = ReviewWatcher.newOnes(items, "owner", 100_000);
        assertEquals(1, found.size());
        assertEquals(later, found.get(0));
    }

    @Test
    public void editedReviewIsNotNew() {
        assertTrue(ReviewWatcher.newOnes(Arrays.asList(review("b", 50, 200)), "owner", 100_000)
                .isEmpty());
    }
}
