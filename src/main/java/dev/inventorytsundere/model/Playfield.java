package dev.inventorytsundere.model;

import java.util.ArrayList;
import java.util.List;

/** GUI-space geometry. Positions are top-left sprite coordinates, not raw display pixels. */
public final class Playfield {
    public record View(int width, int height, int left, int top, int panelWidth, int panelHeight,
                       boolean bookOpen, boolean bookNarrow, boolean effects, boolean chest) {
        public View(int width, int height, int left, int top, int panelWidth, int panelHeight,
                    boolean bookOpen, boolean bookNarrow, boolean effects) {
            this(width, height, left, top, panelWidth, panelHeight, bookOpen, bookNarrow, effects, false);
        }
    }

    public record Point(double x, double y) {
        double distance2(Point p) { double dx = x - p.x, dy = y - p.y; return dx * dx + dy * dy; }
    }

    /** A legal drag rectangle and its horizontal walking rail. */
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

    private final List<Zone> zones = new ArrayList<>(5);
    private final View view;
    private final int size;
    private final int occupiedLeft, occupiedRight, occupiedTop, occupiedBottom;
    private Zone chase;

    public Playfield(View view, int size) {
        this.view = view;
        this.size = size;
        occupiedLeft = view.left - (view.bookOpen ? 184 : 0);
        occupiedRight = view.effects ? view.width : view.left + view.panelWidth;
        occupiedTop = view.top - 2;
        occupiedBottom = view.top + view.panelHeight + 2;
        if (view.bookOpen && view.bookNarrow) return;
        double x0 = 1, y0 = 1, x1 = view.width - size - 1, y1 = view.height - size - 1;
        if (size <= 0 || x0 > x1 || y0 > y1) return;

        // The middle strip includes the slots now. A wide recipe book and active effects
        // keep their own side of the panel. Every normal player hotbar has nine cells.
        double l = view.bookOpen ? Math.max(x0, view.left) : x0;
        double r = view.effects ? Math.min(x1, view.left + view.panelWidth - size) : x1;
        zone(l, r, y0, y1, hotbarCenterX(0) - size * .5, hotbarCenterX(8) - size * .5,
                hotbarCenterY() - 8 - size * (44.0 / 48));
        if (zones.isEmpty()) return;
        double top = Math.min(y1, occupiedTop - size - 1);
        double bottom = Math.max(y0, occupiedBottom + 1);
        double right = Math.max(x0, occupiedRight + 2);
        double left = Math.min(x1, occupiedLeft - size - 2);
        zone(x0, x1, y0, top, view.left, view.left + view.panelWidth - size, top);
        zone(right, x1, y0, y1, right, right + 86, view.top + view.panelHeight - size - 16);
        zone(x0, left, y0, y1, left - 86, left, view.top + view.panelHeight - size - 16);
        zone(x0, x1, bottom, y1, view.left, view.left + view.panelWidth - size, bottom);
        // Prefer a free horizontal lane for the chase. In cramped layouts the player
        // can still poke the sprite using Alt+click without touching an occupied slot.
        chase = initial();
        for (int i = 1; i < zones.size(); i++) {
            Zone candidate = zones.get(i);
            if (chase == initial() || candidate.railEnd - candidate.railStart > chase.railEnd - chase.railStart)
                chase = candidate;
        }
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
    Zone chase() { return chase; }
    public double hotbarCenterX(int index) { return view.left + 16 + 18 * index; }
    public double hotbarCenterY() { return view.top + view.panelHeight - 16; }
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
        // A drop inside the panel stays there instead of snapping to an outer edge.
        // Leave a small patch to pace on; snap the soles to the hotbar near its rim.
        if (x + size * .5 >= view.left && x + size * .5 < view.left + view.panelWidth &&
            y + size * .5 >= view.top && y + size * .5 < view.top + view.panelHeight &&
            initial().contains(x, y)) {
            if (Math.abs(y - initial().railY) <= 6) return initial();
            Zone z = initial();
            double a = Math.max(z.minX, Math.min(x, Math.max(view.left, x - 25)));
            double b = Math.min(z.maxX, Math.max(x, Math.min(view.left + view.panelWidth - size, x + 25)));
            return new Zone(z.minX, z.maxX, z.minY, z.maxY, a, b, y);
        }
        Zone best = null;
        Point current = new Point(x,y);
        for (int i = 1; i < zones.size(); i++) {
            Zone z = zones.get(i);
            if (z.contains(x,y) && (best == null || z.rest(x).distance2(current) < best.rest(x).distance2(current))) best = z;
        }
        return best != null ? best : initial();
    }
    static double clamp(double value, double min, double max) { return Math.max(min, Math.min(max, value)); }
}
