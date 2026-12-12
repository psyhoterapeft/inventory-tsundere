package dev.inventorytsundere.client;

import dev.inventorytsundere.model.HudMood;
import dev.inventorytsundere.model.HudPatrol;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;

import java.lang.ref.WeakReference;

/** Client-thread bridge from the gameplay HUD to an inventory. Never retain a world or item. */
final class MoodContext {
    private static WeakReference<ClientPlayerEntity> owner = new WeakReference<>(null);
    private static HudMood mood = new HudMood();

    private MoodContext() { }

    private static ClientPlayerEntity player() {
        var current = MinecraftClient.getInstance().player;
        if (current != owner.get()) {
            owner = new WeakReference<>(current);
            mood = new HudMood();
        }
        return current;
    }

    private static boolean needsCare(ClientPlayerEntity player) {
        return player == null || HudMood.lowHealth(player.getHealth(), player.getMaxHealth());
    }

    static void draw(DrawContext context, HudPatrol.Route route, HudPatrol.Frame patrol) {
        var player = player();
        if (player == null || !player.isAlive()) return;
        boolean active = player.isMovingHorizontally() || player.isUsingItem() || player.handSwinging
                || (!player.isOnGround() && Math.abs(player.getVelocity().y) > .01);
        var status = new HudMood.Status(player.age, active, player.isSprinting(), needsCare(player));
        var frame = mood.frame(status, route, patrol, Wardrobe.restVariant());
        if (frame.fellAsleep()) Wardrobe.unlockStar();
        CompanionRenderer.drawSprite(context, frame.x(), frame.y(), route.size(),
                frame.row(), frame.column(), frame.right(), 255);
    }

    static boolean suppressPranks() { return needsCare(player()); }

    static String takeWakeLine() {
        var player = player();
        return player != null && mood.enterMenu(player.age, needsCare(player)) ? "inventory_tsundere.wake" : null;
    }
}
