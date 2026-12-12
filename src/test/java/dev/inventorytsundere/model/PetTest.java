package dev.inventorytsundere.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PetTest {
    private static Playfield regular() {
        return new Playfield(new Playfield.View(427,240,125,37,176,166,false,false,false),32);
    }
    private static Pet open(Playfield f) { Pet p=new Pet(); p.layout(f); return p; }
    private static void press(Pet p) { assertTrue(p.startPointer(p.x()+16,p.y()+16,0,false,0)); }
    @Test void noInteractionOnItemsModifiersOrOtherButtons() {
        Pet p=open(regular()); double x=p.x()+16,y=p.y()+16;
        assertFalse(p.startPointer(133,110,0,false,0));
        assertFalse(p.startPointer(p.x(),p.y(),0,false,0));
        assertFalse(p.startPointer(x,y,0,true,0));
        assertFalse(p.startPointer(x,y,0,false,1));
        assertFalse(p.startPointer(x,y,1,false,0));
        assertFalse(p.releasePointer(x,y,0));
    }
    @Test void clickHasOneReactionNotADrag() {
        Pet p=open(regular()); press(p);
        assertTrue(p.releasePointer(p.x()+17,p.y()+16,0));
        assertEquals(Pet.Pose.POUT,p.pose());
        assertFalse(p.captured()); assertFalse(p.releasePointer(0,0,0));
        for (int i=0;i<140;i++) p.advance(.016);
        assertEquals(Pet.Pose.IDLE,p.pose());
    }
    @Test void dragAnimationFollowsThenLandsAndStops() {
        Pet p=open(regular()); press(p);
        p.movePointer(412,85);
        assertEquals(Pet.Pose.DRAG,p.pose());
        double startX=p.x(),startY=p.y();
        for (int i=0;i<23;i++) p.advance(.016);
        assertNotEquals(0,p.frame()); assertEquals(startX,p.x()); assertEquals(startY,p.y());
        assertFalse(p.releasePointer(412,85,1)); assertTrue(p.captured()); // unrelated release
        assertTrue(p.releasePointer(412,85,0)); assertFalse(p.captured());
        boolean landed=false;
        for (int i=0;i<105;i++) { p.advance(.016); landed|=p.pose()==Pet.Pose.LAND; assertTrue(p.field().safe(p.x(),p.y())); }
        assertTrue(landed); assertEquals(Pet.Pose.IDLE,p.pose()); assertNotEquals(startY,p.y());
    }
    @Test void idleTurnsIntoPatrolWithoutClicks() {
        Pet p=open(regular()); double initial=p.x();
        for (int i=0;i<150;i++) p.advance(.016);
        assertNotEquals(initial,p.x()); assertEquals(Pet.Pose.RUN,p.pose());
        for (int i=0;i<2500;i++){p.advance(.016);assertTrue(p.field().safe(p.x(),p.y()));}
    }
    @Test void bookOwnsNarrowScreenAndResizeNeverLeavesGhostGrab() {
        Pet p=open(regular()); press(p);
        var modal=new Playfield(new Playfield.View(320,220,72,27,176,166,true,true,false),32);
        p.layout(modal); assertFalse(p.visible());
        assertTrue(p.releasePointer(4,4,0)); assertFalse(p.captured()); assertFalse(p.startPointer(4,4,0,false,0));
        p.layout(regular()); assertTrue(p.visible()); assertFalse(p.captured());
        press(p); p.clear(); assertFalse(p.visible()); assertFalse(p.captured());
        p.layout(regular()); assertFalse(p.releasePointer(0,0,0));
    }
    @Test void allDisplayScalesPathsAndReleaseSweepsStayOnScreenAndClearOfSidePanels() {
        java.util.Random random=new java.util.Random(0xB055);
        for (int width:new int[]{240,320,427,640,854}) for (int height:new int[]{180,230,240,300,480}) {
            for (int size:new int[]{24,32,40}) for (boolean book:new boolean[]{false,true}) for (boolean effects:new boolean[]{false,true}) {
                int left=(width-176)/2+(book && width>=379 ? 77 : 0);
                Playfield f=new Playfield(new Playfield.View(width,height,left,(height-166)/2,176,166,book,width<379,effects),size);
                Pet p=open(f);
                if (!p.visible()) { assertFalse(f.available());continue; }
                assertTrue(f.safe(p.x(),p.y()));
                for (int i=0;i<15;i++) {
                    assertTrue(p.startPointer(p.x()+size/2.,p.y()+size/2.,0,false,0));
                    double x=random.nextDouble()*(width+80)-40, y=random.nextDouble()*(height+80)-40;
                    p.movePointer(x,y);
                    assertTrue(f.safe(p.x(),p.y()));
                    assertTrue(p.x()>=0 && p.y()>=0 && p.x()+size<=width && p.y()+size<=height);
                    if (p.y()+size > f.view().top() && p.y() < f.view().top()+166) {
                        if (book) assertTrue(p.x()>=left || p.x()+size<=left-184);
                        if (effects) assertTrue(p.x()+size<=left+176);
                    }
                    assertTrue(p.releasePointer(x,y,0));
                    for (int j=0;j<40;j++) { p.advance(.025); assertTrue(f.safe(p.x(),p.y())); }
                }
            }
        }
    }
    @Test void resizingAndChangingSizeDuringDragKeepsNewHitboxSafe() {
        Pet p=open(regular()); press(p);
        p.movePointer(500,500);
        p.layout(new Playfield(new Playfield.View(345,235,84,34,176,166,false,false,true),40));
        assertTrue(p.field().safe(p.x(),p.y())); assertTrue(p.captured());
        p.movePointer(88,75); assertTrue(p.field().safe(p.x(),p.y()));
        assertTrue(p.releasePointer(88,75,0)); assertFalse(p.captured());
    }
}
