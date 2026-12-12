package dev.inventorytsundere.client;

import dev.inventorytsundere.model.*;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** One instance per InventoryScreen. Creative, containers and the world HUD do not acquire one. */
public final class Companion {
    private static final Identifier ATLAS=Identifier.of("inventory_tsundere","textures/gui/tsundere.png");
    private final Pet pet=new Pet();
    private long lastFrame;
    private int line;
    private boolean pendingRelease;

    public void sync(Playfield.View view) {
        Settings s=Settings.INSTANCE;
        if (!s.enabled) { if (pet.field()!=null) clear(); return; }
        if (pet.field()==null || !view.equals(pet.field().view()) || pet.field().size()!=s.size) {
            pet.layout(new Playfield(view,s.size));
        }
    }
    public void render(DrawContext graphics, TextRenderer text) {
        long now=System.nanoTime();
        if (lastFrame!=0) pet.advance((now-lastFrame)*1e-9);
        lastFrame=now;
        if (!pet.visible()) return;
        int n=pet.field().size(), x=(int)Math.round(pet.x()), y=(int)Math.round(pet.y());
        int u=pet.frame()*48, v=pet.pose().row*48;
        // Mirror texture coordinates, not the geometry (keeps triangle winding and GUI clipping stable).
        boolean right=pet.facingRight();
        graphics.drawTexture(RenderPipelines.GUI_TEXTURED,ATLAS,x,y,(float)(right ? u : u+48),(float)v,
                n,n,right ? 48 : -48,48,384,240);
        if (pet.pose()==Pet.Pose.POUT) bubble(graphics,text,x,y,n);
    }
    private void bubble(DrawContext g, TextRenderer font, int x, int y, int n) {
        Text message=Text.translatable("inventory_tsundere.pout."+line);
        int w=font.getWidth(message)+8,h=font.fontHeight+5;
        int[][] candidates={{x+(n-w)/2,y-h-2},{x+n+2,y+(n-h)/2},
                {x-w-2,y+(n-h)/2},{x+(n-w)/2,y+n+2}};
        for (int[] pos:candidates) {
            int a=pos[0], b=pos[1];
            if (!pet.field().outsideWidgets(a,b,a+w,b+h)) continue;
            g.fill(a+1,b,a+w-1,b+h,0xF32A2034);
            g.fill(a,b+1,a+w,b+h-1,0xF32A2034);
            g.fill(a+2,b,a+w-2,b+1,0xFFF2ABCA);
            g.drawText(font,message,a+4,b+3,0xFFFFE6EF,false);
            break;
        }
    }
    public boolean press(Click event, boolean carrying) {
        boolean start=pet.startPointer(event.x(),event.y(),event.button(),carrying,event.modifiers() & (GLFW.GLFW_MOD_SHIFT|GLFW.GLFW_MOD_CONTROL|GLFW.GLFW_MOD_ALT|GLFW.GLFW_MOD_SUPER));
        if (start) { pendingRelease=true; line=(line+1)%3; }
        return start;
    }
    public boolean drag(Click event) {
        if (!pendingRelease || event.button()!=0) return false;
        pet.movePointer(event.x(),event.y()); return true;
    }
    public boolean release(Click event) {
        if (!pendingRelease || event.button()!=0) return false;
        pendingRelease=false; pet.releasePointer(event.x(),event.y(),event.button()); return true;
    }
    /** Only explicit Alt combinations in the player's own inventory. */
    public boolean key(KeyInput input) {
        if (input.modifiers()!=GLFW.GLFW_MOD_ALT) return false;
        if (input.key()==GLFW.GLFW_KEY_T) { Settings.INSTANCE.toggle(); if (!Settings.INSTANCE.enabled) clear(); return true; }
        if (input.key()==GLFW.GLFW_KEY_R) { Settings.INSTANCE.cycleSize(); return true; }
        return false;
    }
    public void closed() { pendingRelease=false; clear(); }
    private void clear() { pet.clear(); lastFrame=0; }
}
