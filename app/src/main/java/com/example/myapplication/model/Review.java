package com.example.myapplication.model;

import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;

/** One review per user and spot, stored at {@code spotMeta/{spotKey}/reviews/{uid}}. */
public class Review {

    private String authorId;
    private int rating;
    @Nullable
    private String comment;
    private boolean hasPhoto;
    private boolean checkinBadge;
    @Nullable
    private Timestamp createdAt;
    @Nullable
    private Timestamp updatedAt;
    private String status;

    public Review() {
        // Required by Firestore.
    }

    public String getAuthorId() {
        return authorId;
    }

    public void setAuthorId(String authorId) {
        this.authorId = authorId;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    @Nullable
    public String getComment() {
        return comment;
    }

    public void setComment(@Nullable String comment) {
        this.comment = comment;
    }

    /** The image itself is a separate document, see docs/contracts.md section 2. */
    public boolean getHasPhoto() {
        return hasPhoto;
    }

    public void setHasPhoto(boolean hasPhoto) {
        this.hasPhoto = hasPhoto;
    }

    public boolean isCheckinBadge() {
        return checkinBadge;
    }

    public void setCheckinBadge(boolean checkinBadge) {
        this.checkinBadge = checkinBadge;
    }

    @Nullable
    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(@Nullable Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    @Nullable
    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(@Nullable Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
