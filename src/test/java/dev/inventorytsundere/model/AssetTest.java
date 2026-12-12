package dev.inventorytsundere.model;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AssetTest {
    private static final String ROOT = "/assets/inventory_tsundere/";

    @Test void allOutfitsHaveEveryPoseAndDistinctTransparentFrames() throws Exception {
        Set<Integer> rows = new HashSet<>();
        for (Pet.Pose pose : Pet.Pose.values()) {
            assertTrue(rows.add(pose.row), "Two poses share row " + pose.row);
            assertTrue(pose.row >= 0 && pose.row < 11 && pose.period > 0);
        }
        assertEquals(11, rows.size());
        Set<Integer> seen = new HashSet<>();
        for (String suffix : List.of("", "_star", "_mint")) {
            checkOutfit(suffix, seen);
        }
    }

    private void checkOutfit(String suffix, Set<Integer> seen) throws Exception {
        try (var in = getClass().getResourceAsStream(ROOT + "textures/gui/tsundere" + suffix + ".png")) {
            assertNotNull(in);
            BufferedImage atlas = ImageIO.read(in);
            assertEquals(384, atlas.getWidth());
            assertEquals(816, atlas.getHeight());
            assertTrue(atlas.getColorModel().hasAlpha());
            for (int row = 0; row < 17; row++) {
                String pose = "tsundere" + suffix + " row " + row;
                Set<Integer> hashes = new HashSet<>();
                for (int c = 0; c < 8; c++) {
                    int[] px = atlas.getRGB(c * 48, row * 48, 48, 48, null, 0, 48);
                    hashes.add(Arrays.hashCode(px));
                    long nonempty = Arrays.stream(px).filter(p -> (p >>> 24) != 0).count();
                    assertTrue(nonempty > 100 && nonempty < 1700, pose + " frame " + c);
                    assertTrue(Arrays.stream(px).allMatch(p -> (p >>> 24) == 0 || (p >>> 24) == 255),
                            "Pixel art must use binary alpha: " + pose + " frame " + c);
                }
                assertTrue(hashes.size() >= 7, "Animation must move: " + pose);
                assertTrue(seen.add(hashes.hashCode()), "Repeated animation: " + pose);
            }
        }
    }

    private JsonObject translations(String locale) throws Exception {
        try (var in = getClass().getResourceAsStream(ROOT + "lang/" + locale + ".json")) {
            assertNotNull(in);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test void bothLanguagesCoverEveryDialogueChoiceAndHint() throws Exception {
        JsonObject ru = translations("ru_ru"), en = translations("en_us");
        assertEquals(ru.keySet(), en.keySet());
        for (JsonObject locale : List.of(ru, en)) {
            for (String group : List.of("pout", "idle", "drag", "land", "chest", "sneak",
                    "snatch", "flee", "resist", "return", "celebrate", "snack", "gem")) {
                Set<String> choices = new HashSet<>();
                for (int line = 0; line < 6; line++) {
                    String key = "inventory_tsundere." + group + "." + line;
                    assertTrue(locale.has(key), key);
                    String text = locale.get(key).getAsString().trim();
                    assertFalse(text.isBlank(), key);
                    assertTrue(choices.add(text), "Repeated line within " + group + ": " + text);
                }
            }
            for (String suffix : List.of("hint", "empty", "wake", "feint", "wardrobe.hint", "wardrobe.classic",
                    "wardrobe.star", "wardrobe.mint", "auto_prank.on", "auto_prank.off", "dialogue.on", "dialogue.off")) {
                String key = "inventory_tsundere." + suffix;
                assertTrue(locale.has(key), key);
                assertFalse(locale.get(key).getAsString().isBlank(), key);
            }
        }
    }
}
