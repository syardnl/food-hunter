package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

/** One entry of the notification history, at {@code users/{uid}/notifications/{id}}. */
public class NotificationItem {

    public enum Type { PET_HUNGRY, NEW_REVIEW }

    /** The document's name, not a stored field. */
    @DocumentId
    private String id;
    /** A name from Type. Text, so an entry from a newer app version can still be read. */
    private String type;
    private String title;
    private String message;
    @Nullable
    private String spotKey;
    @Nullable
    private Timestamp createdAt;
    @Nullable
    private Timestamp readAt;

    public NotificationItem() {
        // Required by Firestore.
    }

    public NotificationItem(@NonNull String id, @NonNull Type type, @NonNull String title,
            @NonNull String message, @Nullable String spotKey) {
        this.id = id;
        this.type = type.name();
        this.title = title;
        this.message = message;
        this.spotKey = spotKey;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    @Nullable
    public String getSpotKey() {
        return spotKey;
    }

    public void setSpotKey(@Nullable String spotKey) {
        this.spotKey = spotKey;
    }

    @Nullable
    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(@Nullable Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    /** Null while it is unread. */
    @Nullable
    public Timestamp getReadAt() {
        return readAt;
    }

    public void setReadAt(@Nullable Timestamp readAt) {
        this.readAt = readAt;
    }
}
