package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.util.CheckInRules.Answer;

import org.junit.Test;

public class CheckInRulesTest {

    @Test
    public void limitsAreIncluded() {
        assertEquals(Answer.OK, CheckInRules.check(20, 20, 0));
        assertEquals(Answer.OK, CheckInRules.check(100, 50, 60_000));
        assertEquals(Answer.TOO_FAR, CheckInRules.check(100.1, 20, 0));
        assertEquals(Answer.TOO_INACCURATE, CheckInRules.check(20, 50.1f, 0));
        assertEquals(Answer.TOO_OLD, CheckInRules.check(20, 20, 60_001));
    }

    @Test
    public void unusableValuesAreRefused() {
        assertEquals(Answer.TOO_FAR, CheckInRules.check(Double.NaN, 20, 0));
        assertEquals(Answer.TOO_INACCURATE, CheckInRules.check(20, 0, 0));
        assertEquals(Answer.TOO_INACCURATE, CheckInRules.check(20, Float.NaN, 0));
    }

    @Test
    public void inaccuracyIsReportedBeforeDistance() {
        assertEquals(Answer.TOO_INACCURATE, CheckInRules.check(300, 80, 0));
    }
}
