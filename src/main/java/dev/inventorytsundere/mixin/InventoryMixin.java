package dev.inventorytsundere.mixin;

import dev.inventorytsundere.client.Companion;
import dev.inventorytsundere.client.PetScreen;
import dev.inventorytsundere.model.Playfield;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(InventoryScreen.class)
abstract class InventoryMixin extends HandledScreen<PlayerScreenHandler> implements PetScreen {
    @Unique private final Companion inventorytsundere$pet=new Companion();

    protected InventoryMixin(PlayerScreenHandler handler, PlayerInventory inventory, Text title) { super(handler,inventory,title); }
    @Override public Companion inventorytsundere$companion() { return inventorytsundere$pet; }
    @Override public void inventorytsundere$syncLayout() {
        var access=(RecipeAccess)(Object)this;
        boolean effects=client.player!=null && !client.player.getStatusEffects().isEmpty();
        inventorytsundere$pet.sync(new Playfield.View(width,height,x,y,backgroundWidth,backgroundHeight,
                access.inventorytsundere$recipeBook().isOpen(),access.inventorytsundere$narrow(),effects));
    }
    @Inject(method="render",at=@At("RETURN"))
    private void inventorytsundere$draw(DrawContext context,int mouseX,int mouseY,float delta,CallbackInfo ci) {
        inventorytsundere$syncLayout(); inventorytsundere$pet.render(context,textRenderer);
    }
    @Inject(method="mouseReleased",at=@At("HEAD"),cancellable=true)
    private void inventorytsundere$release(Click click,CallbackInfoReturnable<Boolean> cir) {
        if (inventorytsundere$pet.release(click)) cir.setReturnValue(true);
    }
}
