package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.model.Review;
import com.google.firebase.Timestamp;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ReviewOrderTest {

    @Test
    public void newestReviewsComeFirst() {
        List<Review> reviews = new ArrayList<>(Arrays.asList(
                review("old", 100L), review("new", 300L), review("notYetSaved", null),
                review("middle", 200L)));
        reviews.sort(ReviewRepository.NEWEST_FIRST);
        List<String> authors = new ArrayList<>();
        for (Review review : reviews) {
            authors.add(review.getAuthorId());
        }
        assertEquals(Arrays.asList("notYetSaved", "new", "middle", "old"), authors);
    }

    private static Review review(String author, Long seconds) {
        Review review = new Review();
        review.setAuthorId(author);
        review.setCreatedAt(seconds == null ? null : new Timestamp(seconds, 0));
        return review;
    }
}
