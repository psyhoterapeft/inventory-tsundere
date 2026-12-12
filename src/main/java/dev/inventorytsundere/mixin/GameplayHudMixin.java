package dev.inventorytsundere.mixin;

import dev.inventorytsundere.client.GameplayCompanion;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
abstract class GameplayHudMixin {
    @Inject(method = "renderHotbar", at = @At("RETURN"))
    private void inventorytsundere$drawOnGameplayHud(DrawContext context, RenderTickCounter ticks, CallbackInfo ci) {
        GameplayCompanion.draw(context);
    }
}
