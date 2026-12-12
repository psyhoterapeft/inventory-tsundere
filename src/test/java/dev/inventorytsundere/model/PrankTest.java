package dev.inventorytsundere.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PrankTest {
    // The local inventory is 166 GUI pixels tall. A generic container adds 18 per row.
    private static Playfield panel(int rows, int size) {
        int height = rows == 0 ? 166 : 114 + rows * 18;
        return new Playfield(new Playfield.View(540, 320, 182, (320 - height) / 2,
                176, height, false, false, false, rows > 0), size);
    }

    private static Pet open(Playfield field) {
        Pet pet = new Pet();
        pet.layout(field);
        return pet;
    }

    private static void advance(Pet pet, int ticks) {
        for (int i = 0; i < ticks; i++) {
            pet.advance(.01);
            assertTrue(pet.frame() >= 0 && pet.frame() < 8);
            assertTrue(pet.itemProgress() >= 0 && pet.itemProgress() <= 1);
            if (pet.visible()) assertTrue(pet.field().safe(pet.x(), pet.y()));
        }
    }

    private static void poke(Pet pet) {
        double x = pet.x() + pet.field().size() * .5, y = pet.y() + pet.field().size() * .5;
        assertTrue(pet.startPointer(x, y, 0, false, 0));
        assertTrue(pet.releasePointer(x, y, 0));
        assertFalse(pet.captured());
    }

    @Test void eachPanelStartsAtPlayerHotbarAndAcceptsInteriorDrops() {
        for (int rows : new int[]{0, 3, 6}) for (int size : new int[]{24, 32, 40}) {
            Playfield field = panel(rows, size);
            Pet pet = open(field);
            assertEquals(field.view().top() + (rows == 0 ? 150 : 98 + 18 * rows), field.hotbarCenterY());
            assertEquals(field.hotbarCenterY() - 8, pet.y() + size * 44.0 / 48, 1e-5);
            assertTrue(pet.x() + size * .5 >= field.hotbarCenterX(0));
            assertTrue(pet.x() + size * .5 <= field.hotbarCenterX(8));
            // An empty slot in the player area or the chest grid should keep Sumi
            // inside on release, not push her back outside as in the previous release.
            double goalX = field.view().left() + 70, goalY = field.view().top() + (rows == 0 ? 96 : 34);
            assertTrue(pet.startPointer(pet.x() + size * .5, pet.y() + size * .5, 0, false, 0));
            pet.movePointer(goalX, goalY);
            assertEquals(Pet.Pose.DRAG, pet.pose());
            assertEquals(goalX, pet.x() + size * .5, .001);
            assertEquals(goalY, pet.y() + size * .5, .001);
            assertTrue(pet.releasePointer(goalX, goalY, 0));
            advance(pet, 90);
            assertEquals(Pet.Pose.IDLE, pet.pose());
            assertEquals(goalX, pet.x() + size * .5, .001);
            assertEquals(goalY, pet.y() + size * .5, .001);
        }
    }

    @Test void rejectsInvalidSourcesOrSimultaneousPranksAndGrabs() {
        Pet pet = new Pet();
        assertFalse(pet.beginPrank(4));
        pet.layout(panel(3, 32));
        assertFalse(pet.beginPrank(-1));
        assertFalse(pet.beginPrank(9));
        assertFalse(pet.beginPrank(0, Double.NaN, 33));
        assertFalse(pet.beginPrank(8, 200, Double.POSITIVE_INFINITY));
        assertTrue(pet.startPointer(pet.x()+16, pet.y()+16, 0, false, 0));
        assertFalse(pet.beginPrank(0));
        pet.releasePointer(pet.x()+16, pet.y()+16, 0);
        advance(pet, 230);
        assertTrue(pet.beginPrank(8));
        assertFalse(pet.beginPrank(1));
        assertEquals(8, pet.sourceIndex());
        assertEquals(pet.field().hotbarCenterX(8), pet.sourceX());
        assertEquals(pet.field().hotbarCenterY(), pet.sourceY());
    }

    @Test void threeDistinctTapsResistThenReturnTheIconToItsOriginalSource() {
        for (int rows : new int[]{0, 3, 6}) {
            Pet pet = open(panel(rows, 32));
            assertTrue(pet.beginPrank(0));
            assertEquals(Pet.Pose.SNEAK, pet.pose());
            assertEquals(0, pet.itemProgress());
            advance(pet, 103);
            assertEquals(Pet.Pose.SNATCH, pet.pose());
            assertTrue(pet.itemProgress() > 0 && pet.itemProgress() < 1);
            advance(pet, 90);
            assertEquals(Pet.Pose.FLEE, pet.pose());
            assertEquals(1, pet.itemProgress());
            assertEquals(3, pet.pokesLeft());
            for (int left = 2; left >= 1; left--) {
                double before = pet.x();
                poke(pet);
                assertEquals(Pet.Pose.RESIST, pet.pose());
                assertEquals(left, pet.pokesLeft());
                // A second mouse-up or a rapid spam-click cannot skip a dodge.
                assertFalse(pet.releasePointer(pet.x()+16, pet.y()+16, 0));
                poke(pet);
                assertEquals(left, pet.pokesLeft());
                advance(pet, 55);
                assertEquals(Pet.Pose.FLEE, pet.pose());
                assertNotEquals(before, pet.x());
            }
            poke(pet);
            assertEquals(Pet.Pose.RETURN, pet.pose());
            assertEquals(0, pet.pokesLeft());
            advance(pet, 32);
            assertTrue(pet.itemProgress() > 0 && pet.itemProgress() < 1);
            assertEquals(pet.field().hotbarCenterX(0), pet.sourceX());
            assertEquals(pet.field().hotbarCenterY(), pet.sourceY());
            advance(pet, 45);
            assertEquals(Pet.Pose.CELEBRATE, pet.pose());
            assertEquals(0, pet.itemProgress());
            advance(pet, 90);
            assertFalse(pet.pranking());
            assertEquals(-1, pet.sourceIndex());
            assertFalse(pet.captured());
        }
    }

    @Test void carryingItemsOtherButtonsAndLongSwipesNeverScoreAPoke() {
        Pet pet = open(panel(6, 40));
        assertTrue(pet.beginPrank(4));
        advance(pet, 190);
        double x = pet.x()+20, y = pet.y()+20;
        assertFalse(pet.startPointer(x, y, 0, true, 0));
        assertFalse(pet.startPointer(x, y, 1, false, 0));
        assertFalse(pet.startPointer(x, y, 0, false, 1));
        assertTrue(pet.startPointer(x, y, 0, false, 0));
        pet.movePointer(x + 24, y);
        assertTrue(pet.releasePointer(x, y, 0));
        assertEquals(3, pet.pokesLeft());
        assertFalse(pet.captured());
    }

    @Test void timeoutCancellationResizeAndCloseAlwaysResetCosmeticState() {
        for (int reset = 0; reset < 4; reset++) {
            Pet pet = open(panel(3, 24));
            assertTrue(pet.beginPrank(8));
            advance(pet, 195);
            assertTrue(pet.startPointer(pet.x()+12, pet.y()+12, 0, false, 0));
            switch (reset) {
                case 0 -> { advance(pet, 2100); assertTrue(pet.visible()); }
                case 1 -> pet.cancelPrank();
                case 2 -> pet.layout(panel(6, 40));
                case 3 -> { pet.clear(); assertFalse(pet.visible()); }
            }
            assertFalse(pet.captured());
            assertFalse(pet.pranking());
            assertEquals(-1, pet.sourceIndex());
            assertEquals(0, pet.itemProgress());
            assertEquals(0, pet.pokesLeft());
            assertFalse(pet.releasePointer(0, 0, 0));
        }
    }
}
