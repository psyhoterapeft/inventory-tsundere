package dev.inventorytsundere.mixin;

import net.minecraft.client.gui.screen.ingame.RecipeBookScreen;
import net.minecraft.client.gui.screen.recipebook.RecipeBookWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RecipeBookScreen.class)
public interface RecipeAccess {
    @Accessor("recipeBook") RecipeBookWidget<?> inventorytsundere$recipeBook();
    @Accessor("narrow") boolean inventorytsundere$narrow();
}
