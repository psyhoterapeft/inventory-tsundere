package dev.inventorytsundere.model;

/** GLFW modifier bits, kept independent of Minecraft so the full input matrix can be tested. */
public final class InputPolicy {
    private InputPolicy() {}
    public static boolean canCapture(boolean occupied, boolean hasCursorItem, int modifiers, int button) {
        int keys = modifiers & 15; // Ignore lock keys; 1=Shift, 2=Ctrl, 4=Alt, 8=Super.
        return button == 0 && !hasCursorItem && (keys == 4 || (keys == 0 && !occupied));
    }
}
