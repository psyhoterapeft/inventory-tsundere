package dev.inventorytsundere.model;

import java.util.ArrayList;
import java.util.List;

/** GUI-space geometry; coordinates refer to the top-left of the sprite, not raw display pixels. */
public final class Playfield {
    public record View(int width, int height, int left, int top, int panelWidth, int panelHeight,
                       boolean bookOpen, boolean bookNarrow, boolean effects) {}

    public record Point(double x, double y) {
        double distance2(Point p) { double dx = x - p.x, dy = y - p.y; return dx * dx + dy * dy; }
    }

    /** In this zone a straight line between any two legal positions never crosses inventory widgets. */
    public record Zone(double minX, double maxX, double minY, double maxY,
                       double railStart, double railEnd, double railY) {
        public boolean contains(double x, double y) {
            return minX - 1e-6 <= x && x <= maxX + 1e-6 && minY - 1e-6 <= y && y <= maxY + 1e-6;
        }
        Point project(double x, double y) {
            return new Point(clamp(x, minX, maxX), clamp(y, minY, maxY));
        }
        Point rest(double x) { return new Point(clamp(x, railStart, railEnd), railY); }
    }

    private final List<Zone> zones = new ArrayList<>(4);
    private final View view;
    private final int size;
    private final int occupiedLeft, occupiedRight, occupiedTop, occupiedBottom;

    public Playfield(View view, int size) {
        this.view = view;
        this.size = size;
        // Tabs protrude past the book's 147px panel; reserve both. For active potion
        // effects the vanilla list can occupy the whole strip to the right of the bag.
        occupiedLeft = view.left - (view.bookOpen ? 184 : 0);
        occupiedRight = view.effects ? view.width : view.left + view.panelWidth;
        occupiedTop = view.top - 2;
        occupiedBottom = view.top + view.panelHeight + 2;
        if (view.bookOpen && view.bookNarrow) return; // Modal recipe book takes priority.
        double x0 = 1, y0 = 1, x1 = view.width - size - 1, y1 = view.height - size - 1;
        if (size <= 0 || x0 > x1 || y0 > y1) return;
        // Prefer resting on the top lip. When it cannot fit, use the right or left margin.
        double upper = Math.min(y1, occupiedTop - size - 1);
        zone(x0, x1, y0, upper, view.left - size * .4, view.left + view.panelWidth - size * .6, upper);
        double right = Math.max(x0, occupiedRight + 1);
        zone(right, x1, y0, y1, right, right + 86, view.top + view.panelHeight - size);
        double left = Math.min(x1, occupiedLeft - size - 1);
        zone(x0, left, y0, y1, left - 86, left, view.top + view.panelHeight - size);
        double lower = Math.max(y0, occupiedBottom + 1);
        zone(x0, x1, lower, y1, view.left - size * .4, view.left + view.panelWidth - size * .6, lower);
    }

    private void zone(double x0,double x1,double y0,double y1,double a,double b,double ground) {
        if (x0 <= x1 && y0 <= y1)
            zones.add(new Zone(x0,x1,y0,y1,clamp(a,x0,x1),clamp(b,x0,x1),clamp(ground,y0,y1)));
    }
    public View view() { return view; }
    public int size() { return size; }
    public List<Zone> zones() { return List.copyOf(zones); }
    public boolean available() { return !zones.isEmpty(); }
    Zone initial() { return zones.getFirst(); }
    public boolean safe(double x, double y) { return zones.stream().anyMatch(z -> z.contains(x,y)); }
    public boolean outsideWidgets(double x0, double y0, double x1, double y1) {
        return x0 >= 0 && y0 >= 0 && x1 <= view.width && y1 <= view.height &&
                (x1 <= occupiedLeft || x0 >= occupiedRight || y1 <= occupiedTop || y0 >= occupiedBottom);
    }
    Point nearest(double x, double y) {
        Point ask = new Point(x,y), best = null;
        for (Zone z : zones) {
            Point p = z.project(x,y);
            if (best == null || p.distance2(ask) < best.distance2(ask)) best = p;
        }
        return best;
    }
    Zone landingZone(double x, double y) {
        Zone best = null;
        Point current = new Point(x,y);
        for (Zone z : zones) {
            if (z.contains(x,y) && (best == null || z.rest(x).distance2(current) < best.rest(x).distance2(current))) best = z;
        }
        return best != null ? best : initial();
    }
    static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
}
