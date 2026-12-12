package dev.inventorytsundere.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HudMoodTest {
    private static final HudPatrol.Route RIGHT = new HudPatrol.Route(365, 401, 299, 20);
    private static final HudPatrol.Route LEFT = new HudPatrol.Route(155, 119, 299, 20);

    private static HudMood.Frame show(HudMood mood, int tick, boolean active, boolean sprint, boolean care) {
        return mood.frame(new HudMood.Status(tick, active, sprint, care),
                RIGHT, HudPatrol.frame(RIGHT, tick / 20d), false);
    }

    private static HudMood sleeping() {
        var mood = new HudMood();
        for (int tick = 0; tick <= 300; tick += 4) show(mood, tick, false, false, false);
        return mood;
    }

    @Test void standSitSleepAndUnlockOnceAtFiveTwentyAndSixtyFps() {
        for (int fps : new int[]{5, 20, 60}) {
            var mood = new HudMood();
            int unlocks = 0;
            for (int i = 0; i < fps * 24; i++) {
                int tick = i * 20 / fps;
                var f = show(mood, tick, false, false, false);
                if (f.fellAsleep()) unlocks++;
                if (tick < 100) assertTrue(f.row() < 2);
                else {
                    assertEquals(tick < 300 ? 11 : 12, f.row());
                    assertEquals(RIGHT.from(), f.x());
                    assertFalse(f.right());
                }
            }
            assertEquals(1, unlocks);
        }
    }

    @Test void walkThenSprintWakesAndCatchesUpBeforeGivingOneMenuReply() {
        var mood = sleeping();
        show(mood, 301, true, false, false);
        var waking = show(mood, 305, true, true, false);
        assertEquals(13, waking.row());
        assertFalse(waking.right());
        var airborne = show(mood, 311, true, true, false);
        assertTrue(airborne.y() < RIGHT.top());
        assertTrue(airborne.right());
        for (int i = 317; i <= 350; i++) {
            var f = show(mood, i, true, true, false);
            assertEquals(HudPatrol.frame(RIGHT, i / 20d).x(), f.x());
            assertTrue(f.row() < 2);
        }
        assertTrue(mood.enterMenu(351, false));
        assertFalse(mood.enterMenu(352, false));
        assertTrue(show(mood, 353, true, true, false).row() < 2);
    }

    @Test void ordinaryActivityAndStaleWakeNeverProduceAReply() {
        var active = new HudMood();
        for (int tick = 0; tick < 600; tick++) {
            assertTrue(show(active, tick, tick % 70 == 0, tick == 599, false).row() < 2);
        }
        assertFalse(active.enterMenu(600, false));
        var lateSprint = sleeping();
        for (int tick = 301; tick <= 311; tick++) show(lateSprint, tick, true, false, false);
        assertTrue(show(lateSprint, 312, true, true, false).row() < 2);
        assertFalse(lateSprint.enterMenu(313, false));
        var expired = sleeping();
        show(expired, 301, true, true, false);
        assertFalse(expired.enterMenu(421, false));
    }

    @Test void quietHeartPreemptsAnyMoodAndClearsPendingDialogue() {
        assertTrue(HudMood.lowHealth(6, 20));
        assertTrue(HudMood.lowHealth(12, 40));
        assertFalse(HudMood.lowHealth(6.1f, 20));
        var mood = sleeping();
        show(mood, 301, true, true, false);
        assertEquals(14, show(mood, 302, true, true, true).row());
        assertTrue(show(mood, 303, true, true, false).row() < 2);
        assertFalse(mood.enterMenu(304, false));
        mood = sleeping();
        show(mood, 301, true, true, false);
        assertFalse(mood.enterMenu(302, true));
        assertFalse(mood.enterMenu(303, false));
    }

    @Test void allPosesStayInTheActiveGutterEvenIfItChangesDuringAHop() {
        var mood = new HudMood();
        var rails = new HudPatrol.Route[]{RIGHT, LEFT, new HudPatrol.Route(206, 206, 9, 12)};
        for (int tick = 0; tick < 340; tick++) {
            var route = rails[tick % rails.length];
            var status = new HudMood.Status(tick, false, tick > 300, tick > 315);
            var f = mood.frame(status, route, HudPatrol.frame(route, tick / 20d), true);
            assertTrue(f.x() >= Math.min(route.from(), route.to()) && f.x() <= Math.max(route.from(), route.to()));
            assertTrue(f.y() >= 0 && f.y() <= route.top());
            assertTrue(f.column() >= 0 && f.column() < 8);
            if (tick >= 100 && tick < 300) assertEquals(15, f.row());
        }
    }

    @Test void unobservedTicksOrAPlayerClockResetDoNotCreateASpuriousWake() {
        var mood = sleeping();
        assertTrue(show(mood, 500, true, true, false).row() < 2);
        assertFalse(mood.enterMenu(501, false));
        mood = sleeping();
        show(mood, 301, true, true, false);
        assertTrue(show(mood, 2, true, true, false).row() < 2);
        assertFalse(mood.enterMenu(3, false));
    }
}
