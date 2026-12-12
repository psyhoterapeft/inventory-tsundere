package dev.inventorytsundere.client;

import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Properties;

/** A single local wardrobe for all worlds. The selected style is always unlocked. */
final class Closet {
    enum Outfit {
        CLASSIC, STAR, MINT;
        final String id = name().toLowerCase(Locale.ROOT);
    }

    private final Path path;
    private final EnumSet<Outfit> available = EnumSet.of(Outfit.CLASSIC);
    private Outfit worn = Outfit.CLASSIC;

    Closet(Path path) {
        this.path = path;
        if (!Files.isRegularFile(path)) return;
        try (var in = Files.newBufferedReader(path)) {
            var props = new Properties();
            props.load(in);
            for (var style : Outfit.values()) {
                if (Boolean.parseBoolean(props.getProperty(style.id))) available.add(style);
                if (available.contains(style) && style.id.equals(props.getProperty("outfit"))) worn = style;
            }
        } catch (IOException | IllegalArgumentException e) {
            LoggerFactory.getLogger("Inventory Tsundere").warn("Could not read wardrobe; using classic", e);
        }
    }

    Outfit worn() { return worn; }

    void unlock(Outfit outfit) {
        // The HUD may report sleep every frame. Write on the first discovery only.
        if (available.add(outfit)) save();
    }

    Outfit cycle() {
        var next = available.size() == 1 ? worn : available.stream()
                .filter(style -> style.ordinal() > worn.ordinal()).findFirst().orElse(Outfit.CLASSIC);
        if (next != worn) {
            worn = next;
            save();
        }
        return worn;
    }

    private void save() {
        try {
            Files.createDirectories(path.getParent());
            Path tmp = Files.createTempFile(path.getParent(), "sumi-wardrobe-", ".tmp");
            try {
                Files.writeString(tmp, "# Inventory Tsundere: classic, star, mint\n"
                        + "outfit=" + worn.id + "\nstar=" + available.contains(Outfit.STAR)
                        + "\nmint=" + available.contains(Outfit.MINT) + "\n");
                try { Files.move(tmp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
                catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally { Files.deleteIfExists(tmp); }
        } catch (IOException e) {
            // A read-only profile can still enjoy the outfits for this game session.
            LoggerFactory.getLogger("Inventory Tsundere").warn("Could not save local wardrobe", e);
        }
    }
}
