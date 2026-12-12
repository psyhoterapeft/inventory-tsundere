package dev.inventorytsundere.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Client-only cosmetics. Never changes the selected hotbar slot or the source item. */
final class Wardrobe {
    private static final Closet LOCAL = new Closet(FabricLoader.getInstance().getConfigDir()
            .resolve("inventory-tsundere-wardrobe.properties"));
    private static final Identifier CLASSIC = atlas("tsundere");
    private static final Identifier STAR = atlas("tsundere_star");
    private static final Identifier MINT = atlas("tsundere_mint");

    private Wardrobe() { }

    private static Identifier atlas(String name) {
        return Identifier.of("inventory_tsundere", "textures/gui/" + name + ".png");
    }

    static Identifier atlas() {
        return switch (LOCAL.worn()) {
            case CLASSIC -> CLASSIC;
            case STAR -> STAR;
            case MINT -> MINT;
        };
    }

    static void unlockStar() { LOCAL.unlock(Closet.Outfit.STAR); }
    static void unlockMint() { LOCAL.unlock(Closet.Outfit.MINT); }
    static boolean restVariant() { return LOCAL.worn() == Closet.Outfit.STAR; }

    static Text cycle() {
        var previous = LOCAL.worn();
        var next = LOCAL.cycle();
        return Text.translatable("inventory_tsundere.wardrobe." + (next == previous ? "hint" : next.id));
    }

    static boolean isSnack(ItemStack item) { return item.contains(DataComponentTypes.FOOD); }

    static boolean isGem(ItemStack item) {
        return item.isOf(Items.DIAMOND) || item.isOf(Items.EMERALD) || item.isOf(Items.AMETHYST_SHARD)
                || item.isOf(Items.LAPIS_LAZULI) || item.isOf(Items.QUARTZ);
    }
}
