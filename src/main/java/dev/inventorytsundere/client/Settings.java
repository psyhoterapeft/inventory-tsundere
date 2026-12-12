package dev.inventorytsundere.client;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;

final class Settings {
    static final Settings INSTANCE = new Settings();
    private final Path path = FabricLoader.getInstance().getConfigDir().resolve("inventory-tsundere.properties");
    boolean enabled = true;
    int size = 32;

    private Settings() {
        if (!Files.isRegularFile(path)) return;
        try (var in=Files.newBufferedReader(path)) {
            var p=new Properties(); p.load(in);
            enabled=!"false".equalsIgnoreCase(p.getProperty("enabled"));
            size=switch (p.getProperty("size","32").trim()) { case "24" -> 24; case "40" -> 40; default -> 32; };
        } catch (IOException | IllegalArgumentException e) {
            LoggerFactory.getLogger("Inventory Tsundere").warn("Could not read settings; using defaults",e);
        }
    }
    void toggle() { enabled=!enabled; save(); }
    void cycleSize() { size = size==24 ? 32 : size==32 ? 40 : 24; save(); }

    private void save() {
        try {
            Files.createDirectories(path.getParent());
            Path tmp=Files.createTempFile(path.getParent(),"inventory-tsundere", ".tmp");
            try {
                Files.writeString(tmp,"# Inventory Tsundere: enabled=true/false; size=24/32/40 GUI pixels\n"
                        +"enabled="+enabled+"\nsize="+size+"\n");
                try { Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
                catch (AtomicMoveNotSupportedException ignored) { Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING); }
            } finally { Files.deleteIfExists(tmp); }
        } catch (IOException e) { LoggerFactory.getLogger("Inventory Tsundere").warn("Could not save settings",e); }
    }
}
