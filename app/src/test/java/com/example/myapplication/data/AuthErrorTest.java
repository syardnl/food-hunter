package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AuthErrorTest {

    @Test
    public void unknownEmailAndWrongPasswordGiveTheSameError() {
        assertEquals(AuthError.WRONG_CREDENTIALS, AuthError.fromCode("ERROR_USER_NOT_FOUND"));
        assertEquals(AuthError.WRONG_CREDENTIALS, AuthError.fromCode("ERROR_WRONG_PASSWORD"));
        assertEquals(AuthError.WRONG_CREDENTIALS, AuthError.fromCode("ERROR_INVALID_CREDENTIAL"));
    }

    @Test
    public void otherCodesAreMapped() {
        assertEquals(AuthError.EMAIL_IN_USE, AuthError.fromCode("ERROR_EMAIL_ALREADY_IN_USE"));
        assertEquals(AuthError.WEAK_PASSWORD, AuthError.fromCode("ERROR_WEAK_PASSWORD"));
        assertEquals(AuthError.ACCOUNT_DISABLED, AuthError.fromCode("ERROR_USER_DISABLED"));
        assertEquals(AuthError.NOT_ENABLED, AuthError.fromCode("ERROR_OPERATION_NOT_ALLOWED"));
        assertEquals(AuthError.UNKNOWN, AuthError.fromCode("ERROR_SOMETHING_NEW"));
        assertEquals(AuthError.UNKNOWN, AuthError.from(new IllegalStateException()));
    }
}
