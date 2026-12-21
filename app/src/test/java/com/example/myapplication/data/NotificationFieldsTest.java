package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.NotificationItem;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;

public class NotificationFieldsTest {

    /** docs/contracts.md section 2. */
    @Test
    public void newEntryIsUnreadAndHasNoIdField() {
        Map<String, Object> fields = NotificationRepository.fields(new NotificationItem("pet_1",
                NotificationItem.Type.PET_HUNGRY, "Title", "Message", null));
        assertEquals(new HashSet<>(Arrays.asList("type", "title", "message", "spotKey",
                "createdAt", "readAt")), fields.keySet());
        assertEquals("PET_HUNGRY", fields.get("type"));
        assertTrue(fields.containsKey("readAt"));
        assertNull(fields.get("readAt"));
    }
}
