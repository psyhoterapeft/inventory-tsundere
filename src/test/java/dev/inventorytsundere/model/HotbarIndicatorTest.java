package dev.inventorytsundere.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HotbarIndicatorTest {
    @Test void reserveTheIndicatorOnTheMainArmSideEvenWhenTheOffhandIsEmpty() {
        var right = HudPatrol.route(540,320,32,true,false,true);
        var left = HudPatrol.route(540,320,32,false,false,true);
        assertTrue(right.from()+right.size() < 270-91);
        assertTrue(left.from() > 270+91);
        assertNull(HudPatrol.route(222,170,40,true,true,true));
        assertNotNull(HudPatrol.route(222,170,40,true,true,false));
        // A 15 px preference must still try 12 px on the narrowest usable route.
        assertEquals(12, HudPatrol.route(266,170,24,true,true,true).size());
        assertEquals(12, HudPatrol.route(262,170,24,false,true,true).size());
    }

    @Test void bothArmsAndAllGuiScalesClearTheActualVanillaRectangles() {
        for (int width=190; width<640; width++) for (int size : new int[]{24,32,40}) {
            for (boolean mainRight : new boolean[]{true,false}) for (boolean offhand : new boolean[]{true,false}) {
                var route = HudPatrol.route(width,240,size,mainRight,offhand,true);
                if (route==null) continue;
                int mid=width/2;
                int from=Math.min(route.from(),route.to()), to=Math.max(route.from(),route.to())+route.size();
                assertTrue(from>=2 && to<=width-2);
                assertTrue(to<=mid-92 || from>=mid+92);
                int indicator=mainRight ? mid+97 : mid-113;
                assertTrue(to<=indicator || from>=indicator+18);
                int otherHand=mainRight ? mid-120 : mid+91;
                if (offhand) assertTrue(to<=otherHand || from>=otherHand+29);
            }
        }
    }
}
