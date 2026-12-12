package dev.inventorytsundere.client;

import dev.inventorytsundere.model.InputPolicy;
import dev.inventorytsundere.model.Pet;
import dev.inventorytsundere.model.Playfield;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.ThreadLocalRandom;

/** One instance per open screen. This class only ever reads real stacks and slots. */
public final class Companion {
    private final Pet pet = new Pet();
    private final CompanionRenderer renderer = new CompanionRenderer();
    private final int[] choices = new int[12];
    private ScreenHandler handler;
    private PlayerInventory player;
    private TextRenderer font;
    private long lastFrame;
    private boolean pendingRelease;
    private double untilPrank = 5, idleChat = 9, speechTime;
    private Text speech;
    private Pet.Pose previous;
    private Slot sourceSlot;
    private ItemStack souvenir = ItemStack.EMPTY;
    private int originalCount;

    public Companion() {
        for (int i=0; i<choices.length; i++) choices[i]=ThreadLocalRandom.current().nextInt(6);
    }

    public void sync(Playfield.View view, ScreenHandler handler, PlayerInventory player, TextRenderer font) {
        this.handler=handler; this.player=player; this.font=font;
        Settings s=Settings.INSTANCE;
        if (!s.enabled || player==null) { if (pet.field()!=null) clear(); return; }
        if (pet.field()==null || !view.equals(pet.field().view()) || pet.field().size()!=s.size) {
            boolean opening=pet.field()==null;
            forgetItem();
            pet.layout(new Playfield(view,s.size));
            previous=pet.pose(); speech=null;
            if (opening && pet.visible()) say(view.chest()?4:1,1.8);
        }
    }

    public void render(DrawContext graphics, int mouseX, int mouseY) {
        long now=System.nanoTime();
        double dt=lastFrame==0 ? 0 : Math.min(.12,(now-lastFrame)*1e-9);
        lastFrame=now;
        if (!pet.visible()) return;
        if (sourceSlot!=null && !sourceStillMatches()) forgetItem();
        pet.advance(dt);
        if (!pet.pranking() && sourceSlot!=null) forgetItem();
        if ((speechTime-=dt)<=0) speech=null;
        if (!pet.pranking() && !pendingRelease && handler.getCursorStack().isEmpty()) {
            if ((untilPrank-=dt)<=0 && (pet.pose()==Pet.Pose.IDLE || pet.pose()==Pet.Pose.RUN)) {
                if (!startPrank()) untilPrank=2;
            }
            if ((idleChat-=dt)<=0) {
                idleChat=10+ThreadLocalRandom.current().nextDouble(7);
                if (speech==null && !pet.pranking()) say(pet.field().view().chest()?4:1,1.8);
            }
        }
        if (previous!=pet.pose()) {
            switch (pet.pose()) {
                case POUT -> say(0,1.5);
                case DRAG -> { if (pet.captured()) say(2,1.2); }
                case LAND -> say(3,1.25);
                case SNEAK -> say(5,.8);
                case SNATCH -> say(souvenir.contains(DataComponentTypes.FOOD)?11:6,.65);
                case FLEE -> { if (previous!=Pet.Pose.RESIST) say(7,2.1); }
                case RESIST -> say(8,1.25);
                case RETURN -> say(9,.70);
                case CELEBRATE -> say(10,1.35);
                default -> { }
            }
            previous=pet.pose();
        }
        renderer.render(graphics,font,pet,souvenir,speech,opacity(mouseX,mouseY));
    }

    private static final String[] GROUPS = {
        "pout","idle","drag","land","chest","sneak","snatch","flee","resist","return","celebrate","snack"
    };
    private void say(int group, double seconds) {
        int line=choices[group];
        choices[group]=(line+1)%6;
        speech=Text.translatable("inventory_tsundere."+GROUPS[group]+"."+line);
        speechTime=seconds;
    }

    private boolean startPrank() {
        if (!pet.visible() || pet.captured() || pet.pranking() || !handler.getCursorStack().isEmpty()) return false;
        Slot chosen=null;
        int seen=0;
        for (Slot slot:handler.slots) {
            if (slot.inventory==player && PlayerInventory.isValidHotbarIndex(slot.getIndex()) &&
                    slot.isEnabled() && slot.hasStack() && ThreadLocalRandom.current().nextInt(++seen)==0)
                chosen=slot;
        }
        if (chosen==null) return false;
        var view=pet.field().view();
        if (!pet.beginPrank(chosen.getIndex(),view.left()+chosen.x+8,view.top()+chosen.y+8)) return false;
        sourceSlot=chosen;
        // Never store a live inventory reference as the render item. No setStack, cursor
        // change, simulated container click, use-item action or packet is required.
        ItemStack original=chosen.getStack();
        originalCount=original.getCount();
        souvenir=original.copyWithCount(1);
        return true;
    }
    private boolean sourceStillMatches() {
        ItemStack current=sourceSlot.getStack();
        return sourceSlot.inventory==player && sourceSlot.getIndex()==pet.sourceIndex() &&
                current.getCount()==originalCount && ItemStack.areItemsAndComponentsEqual(current,souvenir);
    }
    private void forgetItem() {
        if (sourceSlot!=null) {
            untilPrank=30+ThreadLocalRandom.current().nextDouble(15);
            if (pet.pranking()) speech=null;
        }
        sourceSlot=null;
        souvenir=ItemStack.EMPTY;
        pet.cancelPrank();
    }
    private boolean occupied(double mx,double my) {
        var v=pet.field().view();
        double x=mx-v.left(),y=my-v.top();
        for (Slot slot:handler.slots) {
            if (x>=slot.x-1 && x<slot.x+17 && y>=slot.y-1 && y<slot.y+17 && slot.isEnabled() && slot.hasStack())
                return true;
        }
        return false;
    }
    private int opacity(int mouseX,int mouseY) {
        if (pet.captured() || pet.pranking()) return 255;
        if (!handler.getCursorStack().isEmpty()) return 82;
        var v=pet.field().view();
        double n=pet.field().size(), px=pet.x()-v.left(), py=pet.y()-v.top();
        for (Slot slot:handler.slots) {
            if (slot.x+16>px+n*.15 && slot.x<px+n*.85 && slot.y+16>py+n*.05 && slot.y<py+n*.95 &&
                    slot.isEnabled() && slot.hasStack()) {
                if (occupied(mouseX,mouseY) && mouseX>=pet.x() && mouseX<=pet.x()+n &&
                        mouseY>=pet.y() && mouseY<=pet.y()+n) return 74;
                return 155;
            }
        }
        return 255;
    }

    public boolean press(Click event) {
        if (!pet.visible() || pendingRelease) return false;
        var v=pet.field().view();
        if (!v.chest() && event.x()>=v.left()+104 && event.x()<v.left()+124 &&
                event.y()>=v.height()/2-22 && event.y()<v.height()/2-4) return false; // Recipe toggle.
        if (!InputPolicy.canCapture(occupied(event.x(),event.y()), !handler.getCursorStack().isEmpty(),
                event.modifiers(),event.button())) return false;
        if (!pet.startPointer(event.x(),event.y(),event.button(),false,0)) return false;
        pendingRelease=true;
        return true;
    }
    public boolean drag(Click event) {
        if (!pendingRelease || event.button()!=0) return false;
        pet.movePointer(event.x(),event.y()); return true;
    }
    public boolean release(Click event) {
        if (!pendingRelease || event.button()!=0) return false;
        pendingRelease=false;
        pet.releasePointer(event.x(),event.y(),event.button());
        if (!pet.pranking()) untilPrank=Math.max(untilPrank,3);
        return true;
    }
    public boolean key(KeyInput input) {
        if ((input.modifiers()&15)!=GLFW.GLFW_MOD_ALT) return false;
        if (input.key()==GLFW.GLFW_KEY_T) {
            Settings.INSTANCE.toggle();
            if (!Settings.INSTANCE.enabled) clear();
            return true;
        }
        if (input.key()==GLFW.GLFW_KEY_R) { Settings.INSTANCE.cycleSize(); return true; }
        if (input.key()==GLFW.GLFW_KEY_S && pet.visible()) {
            if (!pendingRelease && !pet.pranking() && handler.getCursorStack().isEmpty() && !startPrank()) {
                speech=Text.translatable("inventory_tsundere.empty");
                speechTime=1.5;
            }
            return true;
        }
        return false;
    }
    public void closed() {
        pendingRelease=false; clear();
        player=null; handler=null; font=null;
    }
    private void clear() {
        forgetItem(); pet.clear(); lastFrame=0; speech=null; previous=null; untilPrank=5; idleChat=9;
    }
}
