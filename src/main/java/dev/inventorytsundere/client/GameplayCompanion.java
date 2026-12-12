package dev.inventorytsundere.client;

import dev.inventorytsundere.model.HudPatrol;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Arm;

/** No mouse hooks or slot edits while playing: the HUD pet is decoration only. */
public final class GameplayCompanion {
    private static final GameplayCompanion INSTANCE = new GameplayCompanion();
    private HudPatrol.Route previous;
    private long lastFrame;
    private double elapsed;
    private GameplayCompanion() { }

    public static void draw(DrawContext context) { INSTANCE.render(context); }

    private void render(DrawContext context) {
        var client = MinecraftClient.getInstance();
        if (!Settings.INSTANCE.enabled || client.options.hudHidden || client.currentScreen != null
                || client.player == null || client.player.isSpectator()) {
            previous = null;
            lastFrame = 0;
            return;
        }
        boolean offhand = !client.player.getOffHandStack().isEmpty();
        boolean mainRight = client.player.getMainArm() == Arm.RIGHT;
        var route = HudPatrol.route(context.getScaledWindowWidth(), context.getScaledWindowHeight(),
                Settings.INSTANCE.size, offhand && mainRight, offhand && !mainRight);
        if (route == null) {
            previous = null;
            lastFrame = 0;
            return;
        }
        long now = System.nanoTime();
        if (!route.equals(previous)) elapsed = 0;
        else if (lastFrame != 0) elapsed += Math.min(.12, (now - lastFrame) * 1e-9);
        previous = route;
        lastFrame = now;
        var frame = HudPatrol.frame(route, elapsed);
        CompanionRenderer.drawSprite(context, frame.x(), route.top(), route.size(),
                frame.row(), frame.column(), frame.right(), 255);
    }
}
