package dev.inventorytsundere.model;

import static dev.inventorytsundere.model.Playfield.clamp;

/** Per-screen simulation. No world, inventory, network or rendering dependencies. */
public final class Pet {
    public enum Pose {
        IDLE(0,.200), RUN(1,.090), DRAG(2,.115), LAND(3,.060), POUT(4,.125),
        SNEAK(5,.100), SNATCH(6,.060), FLEE(7,.085), RESIST(8,.060), RETURN(9,.080), CELEBRATE(10,.100);
        public final int row;
        public final double period;
        Pose(int row, double period) { this.row=row; this.period=period; }
    }
    private enum State { IDLE, RUN, PRESS, DRAG, FALL, LAND, POUT, SNEAK, SNATCH, FLEE, RESIST, RETURN, CELEBRATE }
    public static final int POKES = 3;
    private static final double TIMEOUT = 20, RETURN_TIME = .64, CELEBRATION_TIME = .8;
    private Playfield field;
    private Playfield.Zone rail;
    private State state = State.IDLE;
    private double x,y,age, anchorX,anchorY,downX,downY,dropX,dropY,targetX,targetY,dropTime;
    private boolean right = true, captured, tap;
    private int source = -1, remaining;
    private double prankTime, originX, originY;
    private boolean fleeing;

    public void layout(Playfield newField) {
        cancelPrank();
        boolean hadPosition = field != null && field.available();
        field = newField;
        if (!newField.available()) { rail=null; set(State.IDLE); return; }
        if (hadPosition) {
            moveTo(x, y);
            rail=field.landingZone(x,y);
            if (captured) { set(State.DRAG); return; }
            startFall();
        } else {
            home();
            if (captured) set(State.DRAG);
        }
    }
    private void home() {
        rail=field.initial();
        x=rail.railStart()+(rail.railEnd()-rail.railStart())*.68;
        y=rail.railY();
        set(State.IDLE);
    }
    public void clear() {
        field=null; rail=null; captured=false; remaining=0; source=-1; set(State.IDLE);
    }
    public boolean visible() { return field != null && rail != null; }
    public boolean captured() { return captured; }
    public boolean facingRight() { return right; }
    public double x() { return x; }
    public double y() { return y; }
    public Playfield field() { return field; }
    public boolean pranking() { return source >= 0; }
    public int pokesLeft() { return remaining; }
    public int sourceIndex() { return source; }
    public double sourceX() { return originX; }
    public double sourceY() { return originY; }
    public double itemProgress() {
        return switch (state) {
            case SNATCH -> smooth(age / .48);
            case FLEE, RESIST -> 1;
            case RETURN -> 1 - smooth(age / RETURN_TIME);
            default -> 0;
        };
    }
    public Pose pose() {
        return switch (state) {
            case RUN -> Pose.RUN;
            case DRAG, FALL -> Pose.DRAG;
            case LAND -> Pose.LAND;
            case POUT -> Pose.POUT;
            case SNEAK -> Pose.SNEAK;
            case SNATCH -> Pose.SNATCH;
            case FLEE -> Pose.FLEE;
            case RESIST -> Pose.RESIST;
            case RETURN -> Pose.RETURN;
            case CELEBRATE -> Pose.CELEBRATE;
            default -> Pose.IDLE;
        };
    }
    public int frame() {
        int f=(int)(age/pose().period);
        return switch (state) {
            case POUT, LAND, SNATCH, RESIST, RETURN, CELEBRATE -> Math.min(7,f);
            default -> f % 8;
        };
    }

    /** The caller supplies only the GUI position of the cosmetic item's source. */
    public boolean beginPrank(int hotbarIndex) {
        if (!visible()) return false;
        return beginPrank(hotbarIndex, field.hotbarCenterX(hotbarIndex), field.hotbarCenterY());
    }
    public boolean beginPrank(int hotbarIndex, double centerX, double centerY) {
        if (!visible() || captured || pranking() || hotbarIndex < 0 || hotbarIndex > 8 ||
                !Double.isFinite(centerX) || !Double.isFinite(centerY)) return false;
        source=hotbarIndex; originX=centerX; originY=centerY;
        remaining=POKES; prankTime=0;
        right=centerX >= x+field.size()*.5;
        double reachX=centerX-field.size()*(right ? 33 : 15)/48.0;
        pathTo(reachX, centerY - field.size() * .86, .8);
        set(State.SNEAK);
        return true;
    }
    public void cancelPrank() {
        if (!pranking()) return;
        source=-1; remaining=0; captured=false;
        if (visible()) home();
    }
    public boolean startPointer(double mx,double my, int button, boolean carryingItem, int modifiers) {
        if (button != 0 || carryingItem || modifiers != 0 || captured || !visible()) return false;
        int n=field.size();
        if (mx < x+n*.13 || mx >= x+n*.87 || my < y+n*.06 || my >= y+n*.95) return false;
        captured=true; downX=mx; downY=my; anchorX=mx-x; anchorY=my-y;
        tap=state==State.FLEE;
        if (!pranking()) set(State.PRESS);
        return true;
    }
    public void movePointer(double mx, double my) {
        if (!captured || !visible()) return;
        double distance=Math.hypot(mx-downX,my-downY);
        if (pranking()) {
            if (distance > 5) tap=false;
            return;
        }
        if (state == State.PRESS && distance < 3) return;
        if (state != State.DRAG) set(State.DRAG);
        double previous=x;
        moveTo(mx-anchorX, my-anchorY);
        if (Math.abs(x-previous) > .3) right=x>previous;
    }
    public boolean releasePointer(double mx,double my,int button) {
        if (!captured || button != 0) return false;
        movePointer(mx,my); captured=false;
        if (!visible()) return true;
        if (pranking()) {
            if (tap && state == State.FLEE) {
                if (--remaining == 0) startReturn();
                else {
                    right=x < (rail.railStart()+rail.railEnd())*.5;
                    pathTo(x+(right ? 1 : -1)*Math.min(42,rail.railEnd()-rail.railStart()),rail.railY(),.48);
                    targetX=clamp(targetX,rail.railStart(),rail.railEnd());
                    set(State.RESIST);
                }
            }
        } else if (state == State.PRESS) { right=!right; set(State.POUT); }
        else startFall();
        return true;
    }
    private void startReturn() {
        remaining=0;
        right=originX > x+field.size()*.5;
        set(State.RETURN);
    }
    private void startFall() {
        rail=field.landingZone(x,y);
        var target=rail.rest(x);
        pathTo(target.x(), target.y(), clamp(.12 + Math.hypot(x-target.x(),y-target.y())/290.0,.12,.43));
        set(State.FALL);
    }
    private void pathTo(double toX, double toY, double seconds) {
        var target=field.nearest(toX,toY);
        dropX=x; dropY=y; targetX=target.x(); targetY=target.y(); dropTime=seconds;
    }
    private void moveTo(double px, double py) {
        var p=field.nearest(px, py);
        x=p.x(); y=p.y();
    }
    private static double smooth(double t) { t=clamp(t,0,1); return t*t*(3-2*t); }
    private boolean hop(double height) {
        double t=Math.min(1,age/dropTime);
        moveTo(dropX+(targetX-dropX)*smooth(t),dropY+(targetY-dropY)*smooth(t)-height*4*t*(1-t));
        return t>=1;
    }
    /** elapsed is unpaused time, not the clamped animation delta. */
    public void advance(double elapsed) {
        if (!visible() || !Double.isFinite(elapsed) || elapsed <= 0) return;
        if (pranking() && state != State.RETURN && state != State.CELEBRATE) {
            prankTime += elapsed;
            if (prankTime >= TIMEOUT - 1e-8) {
                elapsed = Math.max(0, prankTime - TIMEOUT);
                startReturn();
            }
        }
        // The last two poses stand still. Carry overshoot across their boundaries
        // so neither low FPS nor a single late frame can extend the chase.
        if (state == State.RETURN || state == State.CELEBRATE) {
            age += elapsed;
            if (state == State.RETURN && age >= RETURN_TIME) {
                age -= RETURN_TIME;
                state = State.CELEBRATE;
            }
            if (state == State.CELEBRATE && age >= CELEBRATION_TIME) cancelPrank();
            return;
        }
        // Cap only motion: never teleport a running sprite across the screen.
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
                moveTo(dropX+(targetX-dropX)*(1-(1-t)*(1-t)),dropY+(targetY-dropY)*(targetY>=dropY?t*t:1-(1-t)*(1-t)));
                if (t >= 1) set(State.LAND);
            }
            case LAND -> { if (age >= 8*Pose.LAND.period) set(State.IDLE); }
            case POUT -> { if (age >= 8*Pose.POUT.period) startFall(); }
            case SNEAK -> { if (hop(3)) set(State.SNATCH); }
            case SNATCH -> {
                if (age>=.48) {
                    rail=field.chase();
                    double endpoint=(rail.railStart()+rail.railEnd())*.5;
                    right=endpoint>x;
                    pathTo(endpoint,rail.railY(),.38);
                    fleeing=true;
                    set(State.FLEE);
                }
            }
            case FLEE -> {
                if (captured && tap) return;
                if (fleeing) {
                    if (hop(9)) fleeing=false;
                } else {
                    // Pause halfway through every stride, so even a quick thief can be caught.
                    double speed=20+18*Math.sin(age*5);
                    x+=(right?1:-1)*speed*dt;
                    if (x>=rail.railEnd() || x<=rail.railStart()) {
                        x=clamp(x,rail.railStart(),rail.railEnd()); right=!right;
                    }
                }
            }
            case RESIST -> {
                if (hop(9)) {
                    fleeing=false;
                    set(State.FLEE);
                }
            }
            default -> { /* Pointer drives position; timer drives animation. */ }
        }
    }
    private void set(State next) { state=next; age=0; }
}
