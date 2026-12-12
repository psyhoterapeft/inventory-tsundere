package dev.inventorytsundere.client;

/** Only the survival bag and chest-like screens implement this bridge. */
public interface PetScreen {
    Companion inventorytsundere$companion();
    void inventorytsundere$syncLayout();
}
