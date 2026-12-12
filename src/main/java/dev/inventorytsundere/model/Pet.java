package dev.inventorytsundere.model;

import static dev.inventorytsundere.model.Playfield.clamp;

/** Per-inventory, offline state machine. No inventory packets, threads or world entities. */
public final class Pet {
    public enum Pose {
        IDLE(0,.200), RUN(1,.090), DRAG(2,.115), LAND(3,.060), POUT(4,.125);
        public final int row;
        public final double period;
        Pose(int row, double period) { this.row=row; this.period=period; }
    }
    private enum State { IDLE, RUN, PRESS, DRAG, FALL, LAND, POUT }
    private Playfield field;
    private Playfield.Zone rail;
    private State state = State.IDLE;
    private double x,y,age, anchorX,anchorY,downX,downY,dropX,dropY,targetX,targetY,dropTime;
    private boolean right = true, captured;

    public void layout(Playfield newField) {
        boolean hadPosition = field != null && field.available();
        field = newField;
        if (!newField.available()) { rail=null; set(State.IDLE); return; }
        if (hadPosition) {
            Playfield.Point p = field.nearest(x,y);
            x=p.x(); y=p.y();
            rail=field.landingZone(x,y);
            if (captured) { set(State.DRAG); return; }
            startFall();
        } else {
            rail=field.initial(); x=rail.railStart()+(rail.railEnd()-rail.railStart())*.68; y=rail.railY();
            set(captured ? State.DRAG : State.IDLE);
        }
    }
    public void clear() { field=null; rail=null; captured=false; set(State.IDLE); }
    public boolean visible() { return field != null && rail != null; }
    public boolean captured() { return captured; }
    public boolean facingRight() { return right; }
    public double x() { return x; }
    public double y() { return y; }
    public Playfield field() { return field; }

    public Pose pose() {
        return switch (state) {
            case RUN -> Pose.RUN;
            case DRAG, FALL -> Pose.DRAG;
            case LAND -> Pose.LAND;
            case POUT -> Pose.POUT;
            default -> Pose.IDLE;
        };
    }
    public int frame() {
        int f=(int)(age/pose().period);
        return (state == State.POUT || state == State.LAND) ? Math.min(7,f) : f%8;
    }
    public boolean startPointer(double mx,double my, int button, boolean carryingItem, int modifiers) {
        if (button != 0 || carryingItem || modifiers != 0 || captured || !visible()) return false;
        int n=field.size();
        // Ignore the transparent outer gutter as well as every item or widget position.
        if (mx < x+n*.13 || mx >= x+n*.87 || my < y+n*.06 || my >= y+n*.95) return false;
        captured=true; downX=mx; downY=my; anchorX=mx-x; anchorY=my-y;
        set(State.PRESS); return true;
    }
    public void movePointer(double mx, double my) {
        if (!captured || !visible()) return;
        if (state == State.PRESS && Math.hypot(mx-downX,my-downY) < 3) return;
        if (state != State.DRAG) set(State.DRAG);
        Playfield.Point next=field.nearest(mx-anchorX,my-anchorY);
        if (Math.abs(next.x()-x) > .3) right=next.x()>x;
        x=next.x();y=next.y();
    }
    public boolean releasePointer(double mx,double my,int button) {
        if (!captured || button != 0) return false;
        movePointer(mx,my); captured=false;
        if (!visible()) return true;
        if (state == State.PRESS) { right=!right; set(State.POUT); }
        else startFall();
        return true;
    }
    private void startFall() {
        rail=field.landingZone(x,y);
        var target=rail.rest(x);
        dropX=x; dropY=y; targetX=target.x(); targetY=target.y();
        dropTime=clamp(.12 + Math.hypot(x-targetX,y-targetY)/290.0,.12,.43);
        set(State.FALL);
    }
    public void advance(double elapsed) {
        if (!visible() || !Double.isFinite(elapsed) || elapsed <= 0) return;
        // Avoid teleportation after pause or focus loss; smooth and deterministic at typical frame rates.
        for (double t=Math.min(elapsed,.12); t>1e-8;) {
            double dt=Math.min(.016,t); t-=dt; step(dt);
        }
    }
    private void step(double dt) {
        age+=dt;
        switch (state) {
            case IDLE -> { if (age >= 1.65 && rail.railEnd()-rail.railStart() > 2) set(State.RUN); }
            case RUN -> {
                x+= (right ? 1 : -1)*30*dt;
                if (x >= rail.railEnd() || x <= rail.railStart()) {
                    x=clamp(x,rail.railStart(),rail.railEnd()); right=!right; set(State.IDLE);
                } else if (age >= 2.8) set(State.IDLE);
            }
            case FALL -> {
                double t=Math.min(1,age/dropTime);
                x=dropX+(targetX-dropX)*(1-(1-t)*(1-t));
                y=dropY+(targetY-dropY)*(targetY>=dropY?t*t:1-(1-t)*(1-t));
                if (t >= 1) { x=targetX; y=targetY; set(State.LAND); }
            }
            case LAND -> { if (age >= 8*Pose.LAND.period) set(State.IDLE); }
            case POUT -> { if (age >= 8*Pose.POUT.period) startFall(); }
            default -> { /* Pointer drives position; timer drives animation. */ }
        }
    }
    private void set(State next) { state=next; age=0; }
}
