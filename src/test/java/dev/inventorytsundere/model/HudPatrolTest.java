package dev.inventorytsundere.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HudPatrolTest {
    @Test void rightGutterClearsHotbarAndScreenEdges() {
        var route = HudPatrol.route(540,320,32,false,false);
        assertEquals(365,route.from());
        assertTrue(route.to() > route.from());
        assertTrue(route.to()+route.size() < 540);
        assertTrue(route.top() > 320-32);
        assertTrue(route.top()+route.size() <= 320);
    }

    @Test void offhandOnRightUsesLeftGutter() {
        var route = HudPatrol.route(540,320,40,false,true);
        assertTrue(route.from()+route.size() < 270-91);
        assertTrue(route.to() < route.from());
        assertTrue(route.to() >= 2);
    }

    @Test void narrowScreenShrinksOrSkipsInsteadOfCoveringSlots() {
        var narrow = HudPatrol.route(222,170,40,true,false);
        assertEquals(14, narrow.size());
        assertTrue(narrow.from() >= 222/2+95);
        assertNull(HudPatrol.route(200,100,24,false,false));
    }

    @Test void patrolRunsPausesTurnsAndRemainsWithinRail() {
        var route = HudPatrol.route(540,320,32,false,false);
        assertEquals(route.from(),HudPatrol.frame(route,0).x());
        assertTrue(HudPatrol.frame(route,.5).x() > route.from());
        assertEquals(0,HudPatrol.frame(route,1.4).row());
        assertFalse(HudPatrol.frame(route,2.1).right());
        for (int i=0;i<800;i++) {
            var frame=HudPatrol.frame(route,i*.037);
            assertTrue(frame.x()>=route.from() && frame.x()<=route.to());
            assertTrue(frame.column()>=0 && frame.column()<8);
        }
    }
}
