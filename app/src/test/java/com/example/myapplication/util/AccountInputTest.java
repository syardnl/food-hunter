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
    public void nameAndPasswordLimits() {
        assertFalse(AccountInput.isValidName("a"));
        assertTrue(AccountInput.isValidName("ab"));
        assertTrue(AccountInput.isValidName(repeat("a", 40)));
        assertFalse(AccountInput.isValidName(repeat("a", 41)));
        assertFalse(AccountInput.isValidName("\uD83D\uDE00"));
        assertFalse(AccountInput.isValidNewPassword("1234567"));
        assertTrue(AccountInput.isValidNewPassword("12345678"));
        assertEquals("Ali bin Abu", AccountInput.cleanName("  Ali  bin\nAbu "));
    }

    @Test
    public void unusableAccountNamesAreReplacedOrShortened() {
        assertEquals("Hunter", AccountInput.displayNameOrDefault(null));
        assertEquals("Hunter", AccountInput.displayNameOrDefault(" x "));
        assertEquals("Ali", AccountInput.displayNameOrDefault("Ali"));
        assertEquals(repeat("a", 40), AccountInput.displayNameOrDefault(repeat("a", 60)));
        assertEquals(repeat("a", 39),
                AccountInput.displayNameOrDefault(repeat("a", 39) + "\uD83D\uDE00"));
    }

    private static String repeat(String text, int count) {
        return new String(new char[count]).replace("\0", text);
    }

    @Test
    public void cleanTrimsAndHandlesNull() {
        assertEquals("a@b.co", AccountInput.clean("  a@b.co "));
        assertEquals("", AccountInput.clean(null));
    }
}
