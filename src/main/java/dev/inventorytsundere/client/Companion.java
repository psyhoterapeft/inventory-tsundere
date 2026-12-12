package dev.inventorytsundere.client;

import dev.inventorytsundere.model.InputPolicy;
import dev.inventorytsundere.model.Pet;
import dev.inventorytsundere.model.Playfield;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.KeyInput;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

/** One instance per open screen. This class only ever reads real stacks and slots. */
public final class Companion {
    // Screens share timings, never snapshots, handlers or captures. Weak keys allow
    // the whole player/world to be discarded on disconnect without a lifecycle API.
    private static final Map<PlayerInventory, Session> SESSIONS = new WeakHashMap<>();
    private Session session;
    private final Pet pet = new Pet();
    private final CompanionRenderer renderer = new CompanionRenderer();
    private ScreenHandler handler;
    private PlayerInventory player;
    private TextRenderer font;
    private boolean pendingRelease, automaticPrank, prioritySpeech;
    private double speechTime;
    private Text speech;
    private Pet.Pose previous;
    private Slot sourceSlot;
    private ItemStack souvenir = ItemStack.EMPTY;
    private int originalCount;

    private enum Line {
        POUT, IDLE, DRAG, LAND, CHEST, SNEAK, SNATCH, FLEE, RESIST, RETURN, CELEBRATE, SNACK, GEM;
        final String prefix = "inventory_tsundere." + name().toLowerCase(Locale.ROOT) + ".";
    }

    static final class Session {
        private final int[] choices = new int[Line.values().length];
        private long previousFrame;
        private boolean running;
        private double untilPrank = 5, idleChat;

        Session() {
            for (int i=0; i<choices.length; i++) choices[i]=ThreadLocalRandom.current().nextInt(6);
        }
        double tick(long now, boolean active) {
            double elapsed = active && running ? Math.max(0L, now-previousFrame)*1e-9 : 0;
            previousFrame = now;
            running = active;
            return elapsed;
        }
        void pause() { running=false; }
        boolean readyForPrank(double dt) { return (untilPrank-=dt)<=1e-8; }
        void postpone(double seconds) { untilPrank=Math.max(untilPrank,seconds); }
        void finishedPrank() { untilPrank=30+ThreadLocalRandom.current().nextDouble(15); }
        boolean readyForChat(double dt, boolean opening, boolean wake) {
            idleChat-=dt;
            if (!wake && idleChat>0) return false;
            idleChat=opening ? 9 : 10+ThreadLocalRandom.current().nextDouble(7);
            return true;
        }
    }

    public void sync(Playfield.View view, ScreenHandler handler, PlayerInventory player, TextRenderer font) {
        if (this.player!=player) {
            clear();
            session=player==null ? null : SESSIONS.computeIfAbsent(player, ignored -> new Session());
        }
        this.handler=handler; this.player=player; this.font=font;
        Settings s=Settings.get();
        if (!s.enabled || player==null) { if (pet.field()!=null) clear(); return; }
        if (pet.field()==null || !view.equals(pet.field().view()) || pet.field().size()!=s.size) {
            boolean opening=pet.field()==null;
            forgetItem();
            pet.layout(new Playfield(view,s.size));
            previous=pet.pose(); speech=null; prioritySpeech=false;
            if (opening && pet.visible()) {
                String wake=MoodContext.takeWakeLine();
                if (s.dialogue && !MoodContext.suppressPranks() && session.readyForChat(0,true,wake!=null)) {
                    if (wake!=null) priority(Text.translatable(wake),2.5);
                    else say(view.chest()?Line.CHEST:Line.IDLE,1.8);
                }
            }
        }
    }

    public void render(DrawContext graphics, int mouseX, int mouseY) {
        if (session==null) return;
        var client=MinecraftClient.getInstance();
        boolean active=pet.visible() && !client.isPaused() && client.isWindowFocused();
        double dt=session.tick(System.nanoTime(),active);
        if (!pet.visible()) return;
        var settings=Settings.get();
        boolean wasPranking=pet.pranking();
        boolean quiet=MoodContext.suppressPranks();
        if (sourceSlot!=null && (!sourceStillMatches() || (automaticPrank && quiet))) forgetItem();
        pet.advance(dt);
        if (!pet.pranking() && sourceSlot!=null) forgetItem();
        if ((speechTime-=dt)<=0) { speech=null; prioritySpeech=false; }
        if (active && !quiet && !wasPranking && !pendingRelease && handler.getCursorStack().isEmpty()) {
            if (settings.autoPrank && session.readyForPrank(dt) && !prioritySpeech &&
                    (pet.pose()==Pet.Pose.IDLE || pet.pose()==Pet.Pose.RUN)) {
                if (!startPrank(true)) session.postpone(2);
            }
            if (settings.dialogue && session.readyForChat(dt,false,false) && speech==null && !pet.pranking()) {
                say(pet.field().view().chest()?Line.CHEST:Line.IDLE,1.8);
            }
        }
        if (previous!=pet.pose()) {
            switch (pet.pose()) {
                case POUT -> say(Line.POUT,1.5);
                case DRAG -> { if (pet.captured()) say(Line.DRAG,1.2); }
                case LAND -> say(Line.LAND,1.25);
                case SNEAK -> say(Line.SNEAK,.8);
                case SNATCH -> say(Wardrobe.isGem(souvenir) ? Line.GEM :
                        Wardrobe.isSnack(souvenir) ? Line.SNACK : Line.SNATCH,.65);
                case FLEE -> { if (previous!=Pet.Pose.RESIST) say(Line.FLEE,2.1); }
                case RESIST -> say(Line.RESIST,1.25);
                case RETURN -> say(Line.RETURN,.70);
                case CELEBRATE -> say(Line.CELEBRATE,1.35);
                default -> { }
            }
            previous=pet.pose();
        }
        renderer.render(graphics,font,pet,souvenir,speech,opacity(mouseX,mouseY),settings.dialogue && !prioritySpeech);
    }

    private void say(Line group, double seconds) {
        if (!Settings.get().dialogue || prioritySpeech) return;
        int index=group.ordinal();
        int line=session.choices[index];
        session.choices[index]=(line+1)%6;
        speech=Text.translatable(group.prefix+line);
        speechTime=seconds;
    }

    private void priority(Text message, double seconds) {
        speech=message;
        speechTime=seconds;
        prioritySpeech=true;
    }
    // Explicit control feedback is separate from spontaneous dialogue.
    private void status(Text message) {
        if (pet.visible()) priority(message,1.8);
        else MinecraftClient.getInstance().inGameHud.setOverlayMessage(message,false);
    }

    private boolean startPrank(boolean automatic) {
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
        automaticPrank=automatic;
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
            session.finishedPrank();
            if (pet.pranking()) { speech=null; prioritySpeech=false; }
        }
        automaticPrank=false;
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
        if (sourceSlot!=null && !sourceStillMatches()) forgetItem();
        boolean lastTap=pet.pose()==Pet.Pose.FLEE && pet.pokesLeft()==1;
        pet.releasePointer(event.x(),event.y(),event.button());
        if (lastTap && pet.pose()==Pet.Pose.RETURN) Wardrobe.unlockMint();
        if (!pet.pranking() && session!=null) session.postpone(3);
        return true;
    }
    public boolean key(KeyInput input) {
        if ((input.modifiers()&15)!=GLFW.GLFW_MOD_ALT) return false;
        var settings=Settings.get();
        if (input.key()==GLFW.GLFW_KEY_T) {
            settings.toggle();
            if (!settings.enabled) clear();
            return true;
        }
        if (input.key()==GLFW.GLFW_KEY_R) { settings.cycleSize(); return true; }
        if (input.key()==GLFW.GLFW_KEY_W) { status(Wardrobe.cycle()); return true; }
        if (input.key()==GLFW.GLFW_KEY_P) {
            settings.toggleAutoPrank();
            boolean on=settings.autoPrank;
            if (!on && automaticPrank) forgetItem();
            status(Text.translatable("inventory_tsundere.auto_prank."+(on?"on":"off")));
            return true;
        }
        if (input.key()==GLFW.GLFW_KEY_D) {
            settings.toggleDialogue();
            status(Text.translatable("inventory_tsundere.dialogue."+(settings.dialogue?"on":"off")));
            return true;
        }
        if (input.key()==GLFW.GLFW_KEY_S && pet.visible()) {
            if (!pendingRelease && !pet.pranking() && handler.getCursorStack().isEmpty() && !startPrank(false)) {
                status(Text.translatable("inventory_tsundere.empty"));
            }
            return true;
        }
        return false;
    }
    public void closed() {
        pendingRelease=false; clear();
        player=null; handler=null; font=null; session=null;
    }
    private void clear() {
        forgetItem(); pet.clear(); speech=null; prioritySpeech=false; previous=null;
        if (session!=null) session.pause();
    }
}
