package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.util.GameRules.Badge;
import com.example.myapplication.util.GameRules.Quest;
import com.example.myapplication.util.GameRules.Snapshot;

import org.junit.Test;

public class GameRulesTest {

    @Test
    public void levelsGrowByFiftyMorePointsEachTime() {
        assertEquals(0, GameRules.pointsForLevel(1));
        assertEquals(50, GameRules.pointsForLevel(2));
        assertEquals(150, GameRules.pointsForLevel(3));
        assertEquals(300, GameRules.pointsForLevel(4));
        assertEquals(500, GameRules.pointsForLevel(5));
        assertEquals(1, GameRules.levelFor(0));
        assertEquals(1, GameRules.levelFor(49));
        assertEquals(2, GameRules.levelFor(50));
        assertEquals(3, GameRules.levelFor(299));
        assertEquals(5, GameRules.levelFor(500));
        assertEquals(GameRules.MAX_LEVEL, GameRules.levelFor(Integer.MAX_VALUE));
    }

    @Test
    public void progressInsideALevel() {
        assertEquals(20, GameRules.pointsIntoLevel(70));
        assertEquals(100, GameRules.levelSize(70));
        assertEquals(0, GameRules.pointsIntoLevel(-5));
        assertEquals(0, GameRules.levelSize(Integer.MAX_VALUE));
        assertTrue(GameRules.levelledUp(45, 55));
        assertFalse(GameRules.levelledUp(50, 60));
    }

    @Test
    public void oldPeriodPointsDoNotCount() {
        assertEquals(30, GameRules.currentPeriodPoints("2026-W52", 30, "2026-W52"));
        assertEquals(0, GameRules.currentPeriodPoints("2026-W51", 30, "2026-W52"));
        assertEquals(0, GameRules.currentPeriodPoints(null, 30, "2026-W52"));
    }

    @Test
    public void questsFollowTheProfile() {
        Snapshot fresh = new Snapshot(0, 0, 0, 0, false, false);
        Snapshot busy = new Snapshot(120, 70, 120, 4, true, true);
        for (Quest quest : Quest.values()) {
            assertFalse(quest.done(fresh));
            assertTrue(quest.done(busy));
        }
        assertEquals(GameRules.WEEKLY_GOAL, Quest.WEEKLY_POINTS.progress(busy));
        assertEquals(20, Quest.WEEKLY_POINTS.progress(new Snapshot(20, 20, 20, 1, true, true)));
    }

    @Test
    public void badgesNeedTheirNumber() {
        Snapshot snapshot = new Snapshot(150, 50, 140, 3, true, true);
        assertTrue(Badge.FIRST_BITE.earned(snapshot));
        assertTrue(Badge.PRO_HUNTER.earned(snapshot));
        assertFalse(Badge.LEGEND.earned(snapshot));
        assertTrue(Badge.ON_FIRE.earned(snapshot));
        assertFalse(Badge.WEEK_WARRIOR.earned(snapshot));
        assertTrue(Badge.BUSY_WEEK.earned(snapshot));
        assertFalse(Badge.MONTH_STAR.earned(snapshot));
        assertFalse(Badge.LEVEL_FIVE.earned(snapshot));
        assertEquals(4, GameRules.badgesEarned(snapshot));
        assertEquals(0, GameRules.badgesEarned(new Snapshot(0, 0, 0, 0, false, false)));
    }
}
