package dev.inventorytsundere.mixin;

import dev.inventorytsundere.client.Companion;
import dev.inventorytsundere.client.PetScreen;
import dev.inventorytsundere.model.Playfield;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GenericContainerScreen.class)
abstract class ChestMixin extends HandledScreen<GenericContainerScreenHandler> implements PetScreen {
    @Unique private final Companion inventorytsundere$pet = new Companion();

    protected ChestMixin(GenericContainerScreenHandler handler, PlayerInventory inventory, Text title) { super(handler,inventory,title); }
    @Override public Companion inventorytsundere$companion() { return inventorytsundere$pet; }
    @Override public void inventorytsundere$syncLayout() {
        inventorytsundere$pet.sync(new Playfield.View(width,height,x,y,backgroundWidth,backgroundHeight,
                false,false,false,true), handler, client.player==null ? null : client.player.getInventory(), textRenderer);
    }
}
