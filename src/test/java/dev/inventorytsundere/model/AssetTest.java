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

    @Test void allElevenPosesHaveDistinctAnimatedTransparentFrames() throws Exception {
        try (var in = getClass().getResourceAsStream(ROOT + "textures/gui/tsundere.png")) {
            assertNotNull(in);
            BufferedImage atlas = ImageIO.read(in);
            assertEquals(384, atlas.getWidth());
            assertEquals(528, atlas.getHeight());
            assertTrue(atlas.getColorModel().hasAlpha());
            Set<Integer> rows = new HashSet<>();
            for (Pet.Pose pose : Pet.Pose.values()) {
                int row = pose.row;
                assertTrue(rows.add(row), "Two poses share row " + row);
                assertTrue(row >= 0 && row < 11 && pose.period > 0);
                Set<Integer> hashes = new HashSet<>();
                for (int c = 0; c < 8; c++) {
                    int[] px = atlas.getRGB(c * 48, row * 48, 48, 48, null, 0, 48);
                    hashes.add(Arrays.hashCode(px));
                    long nonempty = Arrays.stream(px).filter(p -> (p >>> 24) != 0).count();
                    assertTrue(nonempty > 100 && nonempty < 1700, pose + " frame " + c);
                    assertTrue(Arrays.stream(px).allMatch(p -> (p >>> 24) == 0 || (p >>> 24) == 255),
                            "Pixel art must use binary alpha: " + pose + " frame " + c);
                }
                assertTrue(hashes.size() >= 3, "Animation must move: " + pose);
            }
            assertEquals(11, rows.size());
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
                    "snatch", "flee", "resist", "return", "celebrate", "snack")) {
                Set<String> choices = new HashSet<>();
                for (int line = 0; line < 6; line++) {
                    String key = "inventory_tsundere." + group + "." + line;
                    assertTrue(locale.has(key), key);
                    String text = locale.get(key).getAsString().trim();
                    assertFalse(text.isBlank(), key);
                    assertTrue(choices.add(text), "Repeated line within " + group + ": " + text);
                }
            }
            for (String key : List.of("inventory_tsundere.hint", "inventory_tsundere.empty")) {
                assertTrue(locale.has(key), key);
                assertFalse(locale.get(key).getAsString().isBlank(), key);
            }
        }
    }
}
