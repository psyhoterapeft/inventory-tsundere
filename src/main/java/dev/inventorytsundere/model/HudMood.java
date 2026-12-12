package dev.inventorytsundere.model;

/** One silent reaction at a time. Input and timers use player ticks, not render frames. */
public final class HudMood {
    private static final int SIT = 100, SLEEP = 300, HOP = 12, WAKE_MEMORY = 120;
    private static final int WALK_TO_SPRINT = 10, APPROACH = 20;
    private static final int RUN_ROW = 1, SIT_ROW = 11, NAP_ROW = 12, WAKE_ROW = 13, HEART_ROW = 14, STAR_ROW = 15;

    public record Status(int tick, boolean active, boolean sprinting, boolean lowHealth) { }
    public record Frame(int x, int y, int row, int column, boolean right, boolean fellAsleep) { }

    private int lastTick = -1, stillSince, lastNap = -1, woke = -1;
    private double nearEdge;

    public static boolean lowHealth(float health, float maximum) {
        return health <= maximum * .30f;
    }

    public Frame frame(Status status, HudPatrol.Route route, HudPatrol.Frame patrol, boolean altRest) {
        int now = status.tick();
        // Do not mistake a hidden HUD, a screen change or a new player for observed rest.
        if (lastTick < 0 || now < lastTick || now - lastTick > 20) {
            stillSince = lastTick = now;
            lastNap = woke = -1;
            nearEdge = 0;
        }
        int elapsed = now - lastTick;
        lastTick = now;
        boolean faceBar = route.from() > route.to();
        if (status.lowHealth()) {
            stillSince = now;
            lastNap = woke = -1;
            nearEdge = 1;
            return new Frame(route.from(), route.top(), HEART_ROW, now / 4 % 8, faceBar, false);
        }
        if (status.active() || status.sprinting()) stillSince = now;
        // W can register a few ticks before Ctrl. A continuous sprint cannot retrigger the hop.
        if (status.sprinting() && lastNap >= 0 && now - lastNap <= WALK_TO_SPRINT) {
            woke = now;
            lastNap = -1;
        }

        int still = now - stillSince;
        if (still >= SIT) {
            nearEdge = 1;
            if (still >= SLEEP) {
                boolean first = lastNap < 0 || now - lastNap > 20;
                lastNap = now;
                return new Frame(route.from(), route.top(), NAP_ROW, (still - SLEEP) / 6 % 8, faceBar, first);
            }
            return new Frame(route.from(), route.top(), altRest ? STAR_ROW : SIT_ROW, (still - SIT) / 4 % 8, faceBar, false);
        }

        // Blend inside the existing safe gutter, including after a resize or an offhand swap.
        double approach = Math.max(0, 1 - (SIT - still) / (double) APPROACH);
        nearEdge = Math.max(approach, nearEdge - elapsed / (double) HOP);
        double weight = nearEdge * nearEdge * (3 - 2 * nearEdge);
        int x = (int) Math.round(patrol.x() + weight * (route.from() - patrol.x()));
        if (woke >= 0 && now - woke < HOP) {
            double t = (now - woke) / (double) HOP;
            int height = (int) Math.round(route.size() * t * (1 - t));
            int column = (int) (t * 8);
            // The first three frames are still lying/sitting: turn only when the feet lift.
            return new Frame(x, Math.max(0, route.top() - height), WAKE_ROW, column, column < 3 ? faceBar : !faceBar, false);
        }
        if (nearEdge > 0) return new Frame(x, route.top(), RUN_ROW, now / 2 % 8, approach > 0 ? faceBar : !faceBar, false);
        return new Frame(x, route.top(), patrol.row(), patrol.column(), patrol.right(), false);
    }

    /** A menu consumes the reminder once, even if speech is disabled. Returning starts a fresh patrol. */
    public boolean enterMenu(int tick, boolean lowHealth) {
        boolean remind = !lowHealth && woke >= 0 && tick >= lastTick && tick - woke < WAKE_MEMORY;
        lastTick = lastNap = woke = -1;
        return remind;
    }
}
