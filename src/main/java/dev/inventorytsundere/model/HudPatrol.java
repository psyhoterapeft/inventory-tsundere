package dev.inventorytsundere.model;

/** A passive patrol in the gutter beside the gameplay hotbar, in GUI pixels. */
public final class HudPatrol {
    private static final int HOTBAR_HALF = 91, GAP = 4, OFFHAND_EXTRA = 30;
    private static final int INDICATOR_LEFT = 22, INDICATOR_RIGHT = 24;
    private static final double SPEED = 29, REST = .65;
    public record Route(int from, int to, int top, int size) { }
    public record Frame(int x, int row, int column, boolean right) { }
    private HudPatrol() { }

    public static Route route(int width, int height, int preference, boolean offhandLeft, boolean offhandRight) {
        return layout(width, height, preference, offhandLeft ? OFFHAND_EXTRA : 0, offhandRight ? OFFHAND_EXTRA : 0);
    }

    /** Vanilla draws the offhand opposite the main arm and the attack indicator on
     * the main-arm side. Reserve the full extent (4 or 6 px + 18 px) even between attacks. */
    public static Route route(int width, int height, int preference, boolean mainRight,
                              boolean hasOffhand, boolean hotbarIndicator) {
        int offhand = hasOffhand ? OFFHAND_EXTRA : 0;
        int indicator = hotbarIndicator ? (mainRight ? INDICATOR_RIGHT : INDICATOR_LEFT) : 0;
        return layout(width, height, preference, mainRight ? offhand : indicator, mainRight ? indicator : offhand);
    }

    private static Route layout(int width, int height, int preference, int leftExtra, int rightExtra) {
        if (height < 36) return null;
        int midpoint = width / 2;
        int leftEdge = midpoint - HOTBAR_HALF - GAP - leftExtra;
        int rightEdge = midpoint + HOTBAR_HALF + GAP + rightExtra;
        int size = Math.min(24, Math.max(12, preference * 5 / 8));
        // Prefer the roomier gutter; if equal, patrol on the right as usual.
        boolean right = rightExtra <= leftExtra;
        for (; size >= 12; size--) {
            Route candidate = side(width, height, size, leftEdge, rightEdge, right);
            if (candidate == null) candidate = side(width, height, size, leftEdge, rightEdge, !right);
            if (candidate != null) return candidate;
        }
        return null;
    }

    private static Route side(int width, int height, int size, int leftEdge, int rightEdge, boolean right) {
        int near = right ? rightEdge : leftEdge - size;
        int far = right ? Math.min(width - size - 2, near + 36) : Math.max(2, near - 36);
        if (near < 2 || near > width - size - 2) return null;
        return new Route(near, far, height - 3 - Math.round(size * 44f / 48), size);
    }

    public static Frame frame(Route route, double elapsed) {
        int distance = Math.abs(route.to - route.from);
        if (distance == 0) return new Frame(route.from, 0, (int)(elapsed / .20) % 8, true);
        double trip = distance / SPEED;
        double phase = elapsed % (2 * (trip + REST));
        boolean back = phase >= trip + REST;
        double step = back ? phase - trip - REST : phase;
        boolean moving = step < trip;
        double progress = Math.min(1, step / trip);
        if (back) progress = 1 - progress;
        boolean faceRight = (route.to > route.from) != back;
        return new Frame((int)Math.round(route.from + (route.to - route.from) * progress),
                moving ? 1 : 0, (int)((moving ? step : step - trip) / .09) % 8, faceRight);
    }
}
