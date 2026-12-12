package dev.inventorytsundere.mixin;

import dev.inventorytsundere.client.PetScreen;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.screen.ingame.RecipeBookScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** These methods belong to RecipeBookScreen in 1.21.11; let all other screen types fall through. */
@Mixin(RecipeBookScreen.class)
abstract class RecipeInputMixin {
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void inventorytsundere$press(Click click,boolean doubled,CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof PetScreen s) {
            s.inventorytsundere$syncLayout();
            var screen=(HandledScreen<?>)(Object)this;
            if (s.inventorytsundere$companion().press(click,!screen.getScreenHandler().getCursorStack().isEmpty())) cir.setReturnValue(true);
        }
    }
    @Inject(method="mouseDragged",at=@At("HEAD"),cancellable=true)
    private void inventorytsundere$drag(Click click,double dx,double dy,CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof PetScreen s && s.inventorytsundere$companion().drag(click)) cir.setReturnValue(true);
    }
    @Inject(method="keyPressed",at=@At("HEAD"),cancellable=true)
    private void inventorytsundere$key(KeyInput input,CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof PetScreen s && s.inventorytsundere$companion().key(input)) cir.setReturnValue(true);
    }
}
