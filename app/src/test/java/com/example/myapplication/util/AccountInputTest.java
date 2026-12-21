package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AccountInputTest {

    @Test
    public void emailMustLookLikeAnEmail() {
        assertTrue(AccountInput.isValidEmail("a@b.co"));
        assertTrue(AccountInput.isValidEmail("2024123456@student.uitm.edu.my"));
        assertTrue(AccountInput.isValidEmail("first.last+tag@example.com"));
        for (String invalid : new String[]{"", "a", "a@b", "@b.co", "a@", "a b@c.co", "a@b..co",
                "a@b.", "a@@b.co"}) {
            assertFalse(invalid, AccountInput.isValidEmail(invalid));
        }
    }

    @Test
    public void cleanTrimsAndHandlesNull() {
        assertEquals("a@b.co", AccountInput.clean("  a@b.co "));
        assertEquals("", AccountInput.clean(null));
    }
}
