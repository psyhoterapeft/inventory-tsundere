package dev.inventorytsundere.mixin;

import dev.inventorytsundere.client.PetScreen;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shared lifecycle for opted-in screens, and the inputs inherited by vanilla chests. */
@Mixin(HandledScreen.class)
abstract class ScreenExitMixin {
    // At this point slot rendering is finished and the matrix is back in screen space.
    // Vanilla cursor stack and tooltips are drawn after us.
    @Inject(method="renderCursorStack",at=@At("HEAD"))
    private void inventorytsundere$draw(DrawContext context, int mouseX, int mouseY, CallbackInfo ci) {
        if ((Object)this instanceof PetScreen s) {
            s.inventorytsundere$syncLayout();
            s.inventorytsundere$companion().render(context,mouseX,mouseY);
        }
    }
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void inventorytsundere$chestPress(Click click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof GenericContainerScreen && (Object)this instanceof PetScreen s) {
            s.inventorytsundere$syncLayout();
            if (s.inventorytsundere$companion().press(click)) cir.setReturnValue(true);
        }
    }
    @Inject(method="mouseDragged",at=@At("HEAD"),cancellable=true)
    private void inventorytsundere$chestDrag(Click click, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof GenericContainerScreen && (Object)this instanceof PetScreen s
                && s.inventorytsundere$companion().drag(click)) cir.setReturnValue(true);
    }
    @Inject(method="keyPressed",at=@At("HEAD"),cancellable=true)
    private void inventorytsundere$chestKey(KeyInput input, CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof GenericContainerScreen && (Object)this instanceof PetScreen s) {
            s.inventorytsundere$syncLayout();
            if (s.inventorytsundere$companion().key(input)) cir.setReturnValue(true);
        }
    }
    @Inject(method="mouseReleased",at=@At("HEAD"),cancellable=true)
    private void inventorytsundere$release(Click click, CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof PetScreen s && s.inventorytsundere$companion().release(click))
            cir.setReturnValue(true);
    }
    @Inject(method="removed",at=@At("HEAD"))
    private void inventorytsundere$closed(CallbackInfo ci) {
        if ((Object)this instanceof PetScreen s) s.inventorytsundere$companion().closed();
    }
}
