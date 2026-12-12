package dev.inventorytsundere.client;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

final class Settings {
    private static final class Client {
        static final Settings INSTANCE = new Settings(FabricLoader.getInstance().getConfigDir());
    }
    static Settings get() { return Client.INSTANCE; }
    private final Path path;
    boolean enabled = true, autoPrank = true, dialogue = true;
    int size = 32;

    Settings(Path directory) {
        path=directory.resolve("inventory-tsundere.properties");
        if (!Files.isRegularFile(path)) return;
        try (var in=Files.newBufferedReader(path)) {
            var p=new Properties(); p.load(in);
            enabled=flag(p, "enabled");
            autoPrank=flag(p, "autoPrank");
            dialogue=flag(p, "dialogue");
            size=switch (p.getProperty("size","32").trim()) { case "24" -> 24; case "40" -> 40; default -> 32; };
        } catch (IOException | IllegalArgumentException e) {
            LoggerFactory.getLogger("Inventory Tsundere").warn("Could not read settings; using defaults",e);
        }
    }
    // Older files only had enabled and size. Missing flags keep the original behaviour.
    private static boolean flag(Properties p, String key) {
        return !"false".equalsIgnoreCase(p.getProperty(key, "true").trim());
    }
    void toggle() { enabled=!enabled; save(); }
    void toggleAutoPrank() { autoPrank=!autoPrank; save(); }
    void toggleDialogue() { dialogue=!dialogue; save(); }
    void cycleSize() { size = size==24 ? 32 : size==32 ? 40 : 24; save(); }

    private void save() {
        try {
            Files.createDirectories(path.getParent());
            Path tmp=Files.createTempFile(path.getParent(),"inventory-tsundere", ".tmp");
            try {
                Files.writeString(tmp,"# Inventory Tsundere: enabled=true/false; size=24/32/40 GUI pixels\n"
                        +"enabled="+enabled+"\nsize="+size+"\nautoPrank="+autoPrank+"\ndialogue="+dialogue+"\n");
                try { Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
                catch (AtomicMoveNotSupportedException ignored) { Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING); }
            } finally { Files.deleteIfExists(tmp); }
        } catch (IOException e) { LoggerFactory.getLogger("Inventory Tsundere").warn("Could not save settings",e); }
    }
}
