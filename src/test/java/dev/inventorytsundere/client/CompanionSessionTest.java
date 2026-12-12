package dev.inventorytsundere.client;

import dev.inventorytsundere.model.Pet;
import dev.inventorytsundere.model.Playfield;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CompanionSessionTest {
    @Test void oldConfigMigratesAndTogglesPersistIndependently(@TempDir Path config) throws Exception {
        Files.writeString(config.resolve("inventory-tsundere.properties"), "enabled=false\nsize=40\n");
        var old = new Settings(config);
        assertFalse(old.enabled);
        assertEquals(40, old.size);
        assertTrue(old.autoPrank && old.dialogue);
        old.toggleAutoPrank();
        var second = new Settings(config);
        assertFalse(second.autoPrank);
        assertTrue(second.dialogue);
        second.toggleDialogue();
        second.toggleAutoPrank();
        var third = new Settings(config);
        assertTrue(third.autoPrank);
        assertFalse(third.dialogue);
        assertFalse(third.enabled);
        assertEquals(40, third.size);
    }

    @Test void openingAnotherContainerDoesNotResetChatterOrPrankCooldown() {
        var session = new Companion.Session();
        assertTrue(session.readyForChat(0, true, false));
        assertFalse(session.readyForPrank(4));
        session.pause();
        assertFalse(session.readyForChat(0, true, false));
        assertTrue(session.readyForPrank(1));
        session.finishedPrank();
        for (int i=0; i<10; i++) {
            session.pause();
            assertFalse(session.readyForPrank(2.9));
            assertFalse(session.readyForChat(0, true, false));
        }
        assertTrue(session.readyForPrank(16));
        assertTrue(session.readyForChat(0, true, true)); // one higher-priority wake reminder
        assertFalse(session.readyForChat(8.99, false, false));
        assertTrue(session.readyForChat(.02, false, false));
    }

    private static Pet chase() {
        var pet = new Pet();
        pet.layout(new Playfield(new Playfield.View(540,320,182,77,176,166,false,false,false),32));
        assertTrue(pet.beginPrank(0));
        return pet;
    }

    @Test void slowFramesDoNotProlongTheTwentySecondDeadline() {
        for (int fps : new int[]{5, 15, 60, 120}) {
            var pet = chase();
            for (int frame=1; frame<20*fps; frame++) pet.advance(1.0/fps);
            assertEquals(Pet.Pose.FLEE, pet.pose());
            pet.advance(1.0/fps);
            assertEquals(Pet.Pose.RETURN, pet.pose(), fps+" FPS");
            pet.advance(.7);
            assertEquals(Pet.Pose.CELEBRATE, pet.pose());
            pet.advance(.75);
            assertFalse(pet.pranking());
        }
    }

    @Test void backgroundTimeDoesNotCountButASingleLateActiveFrameStillFinishes() {
        var session = new Companion.Session();
        var pet = chase();
        long second = 1_000_000_000L;
        pet.advance(session.tick(0,true));
        pet.advance(session.tick(second,true));
        pet.advance(session.tick(2*second,false));
        pet.advance(session.tick(120*second,false));
        pet.advance(session.tick(121*second,true));
        assertTrue(pet.pranking());
        session.pause();
        pet.advance(session.tick(500*second,true));
        assertTrue(pet.pranking());
        pet.advance(session.tick(521*second,true));
        assertFalse(pet.pranking());
        assertEquals(-1,pet.sourceIndex());
    }
}
