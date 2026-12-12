package dev.inventorytsundere.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static dev.inventorytsundere.client.Closet.Outfit.*;
import static org.junit.jupiter.api.Assertions.*;

class ClosetTest {
    @TempDir Path temp;

    @Test void newProfilesDoNotWriteUntilThereIsSomethingToKeep() {
        Path path = temp.resolve("config/wardrobe.properties");
        var closet = new Closet(path);
        assertEquals(CLASSIC, closet.worn());
        assertEquals(CLASSIC, closet.cycle());
        assertFalse(Files.exists(path));
    }

    @Test void chaseCanPrecedeSleepAndUnlocksDoNotAutomaticallyRedressSumi() throws IOException {
        Path path = temp.resolve("config/wardrobe.properties");
        var closet = new Closet(path);
        closet.unlock(MINT);
        assertEquals(CLASSIC, closet.worn());
        assertEquals(MINT, closet.cycle());
        assertEquals(CLASSIC, closet.cycle());
        assertEquals(MINT, closet.cycle());
        closet.unlock(STAR);
        assertEquals(MINT, closet.worn());
        var reopened = new Closet(path);
        assertEquals(MINT, reopened.worn());
        assertEquals(CLASSIC, reopened.cycle());
        assertEquals(STAR, reopened.cycle());
        assertEquals(STAR, new Closet(path).worn());
        assertEquals(MINT, reopened.cycle());
        try (var files = Files.list(path.getParent())) {
            assertEquals(1, files.count(), "Temporary file leaked");
        }
    }

    @Test void sleepOnlySkipsLockedMintAndRepeatedSleepDoesNotWrite() throws IOException {
        Path path = temp.resolve("wardrobe.properties");
        var closet = new Closet(path);
        closet.unlock(STAR);
        assertEquals(STAR, closet.cycle());
        assertEquals(CLASSIC, closet.cycle());
        Files.writeString(path, "# marker\n", java.nio.file.StandardOpenOption.APPEND);
        closet.unlock(STAR);
        assertTrue(Files.readString(path).endsWith("# marker\n"));
        assertEquals(STAR, new Closet(path).cycle());
    }

    @Test void lockedOrUnknownSelectionIsNeverWorn() throws IOException {
        Path path = temp.resolve("wardrobe.properties");
        Files.writeString(path, "outfit=star\nstar=no\nmint=true\n");
        var locked = new Closet(path);
        assertEquals(CLASSIC, locked.worn());
        assertEquals(MINT, locked.cycle());
        Files.writeString(path, "outfit=deleted\nstar=true\n");
        assertEquals(CLASSIC, new Closet(path).worn());
    }
}
