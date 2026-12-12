package dev.inventorytsundere.mixin;

import dev.inventorytsundere.client.PetScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
abstract class ScreenExitMixin {
    @Inject(method="removed",at=@At("HEAD"))
    private void inventorytsundere$closed(CallbackInfo ci) {
        if ((Object)this instanceof PetScreen s) s.inventorytsundere$companion().closed();
    }
}
