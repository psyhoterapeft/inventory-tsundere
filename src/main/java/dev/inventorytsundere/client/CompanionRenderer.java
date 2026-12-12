package dev.inventorytsundere.client;

import dev.inventorytsundere.model.Pet;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** 48 px cells, right-facing; item and text stay readable when Sumi turns. */
final class CompanionRenderer {
    private static final int CREAM=0xFFFFEEF8, PINK=0xFFFFA9CA, MINT=0xFF92F0CB, INK=0xF32A2034;
    private static final int CELL=48, ATLAS_WIDTH=8*CELL, ATLAS_HEIGHT=17*CELL, WHITE_FLAG=16;
    private static final Text KIDDING=Text.translatable("inventory_tsundere.feint");
    private boolean lastDodge, feint;

    void render(DrawContext g, TextRenderer font, Pet pet, ItemStack item, Text speech, int alpha,
                boolean allowFeintSpeech) {
        int n=pet.field().size(), x=(int)Math.round(pet.x()), y=(int)Math.round(pet.y());
        boolean right=pet.facingRight();
        // A single roll on the second dodge. This is purely visual: the final
        // tap, time limit and return path are exactly the same either way.
        boolean dodging=pet.pose()==Pet.Pose.RESIST && pet.pokesLeft()==1;
        if (dodging && !lastDodge) feint=ThreadLocalRandom.current().nextInt(5)==0;
        lastDodge=dodging;
        boolean waving=dodging && feint;
        drawSprite(g,x,y,n,waving ? WHITE_FLAG : pet.pose().row,pet.frame(),right,alpha);
        if (waving && allowFeintSpeech && speech!=null) speech=KIDDING;
        if (pet.pose()==Pet.Pose.SNATCH && !item.isEmpty()) flourish(g,item,x,y,n,pet.frame(),right);
        if (!item.isEmpty() && pet.pranking()) drawSouvenir(g,pet,item,x,y,n,right);
        boolean chasing=pet.pose()==Pet.Pose.FLEE || pet.pose()==Pet.Pose.RESIST;
        if (speech!=null || chasing) bubble(g,font,pet,x,y,n,speech,chasing);
    }

    static void drawSprite(DrawContext g,int x,int y,int n,int row,int column,boolean right,int alpha) {
        int u=column*CELL, v=row*CELL;
        g.drawTexture(RenderPipelines.GUI_TEXTURED,Wardrobe.atlas(),x,y,(float)(right ? u : u+CELL),(float)v,
                n,n,right ? CELL : -CELL,CELL,ATLAS_WIDTH,ATLAS_HEIGHT,(alpha<<24)|0xFFFFFF);
    }

    /** A glint for gems or two tumbling crumbs for snacks, inside the sprite cell. */
    private static void flourish(DrawContext g,ItemStack item,int x,int y,int n,int frame,boolean right) {
        int cx=x+n*(right ? 9 : 39)/CELL;
        int cy=y+n*(21-frame*2)/CELL;
        if (Wardrobe.isGem(item)) {
            int r=frame==3 || frame==4 ? 2 : 1;
            g.fill(cx-r,cy,cx+r+1,cy+1,MINT);
            g.fill(cx,cy-r,cx+1,cy+r+1,MINT);
            g.fill(cx,cy,cx+1,cy+1,CREAM);
        } else if (Wardrobe.isSnack(item)) {
            cy=y+n*(11+frame*3)/CELL;
            g.fill(cx,cy,cx+2,cy+2,0xFFFFBD6A);
            int dx=right ? 3 : -3;
            g.fill(cx+dx,cy-3,cx+dx+1,cy-2,0xFFFFE6B2);
        }
    }

    private static void drawSouvenir(DrawContext g,Pet pet,ItemStack item,int x,int y,int n,boolean right) {
        double sx=pet.sourceX(),sy=pet.sourceY();
        int border=pet.pose()==Pet.Pose.CELEBRATE ? MINT : PINK;
        for (int dx:new int[]{-1,1}) for (int dy:new int[]{-1,1}) {
            int a=(int)sx+(dx<0?-9:8), b=(int)sy+(dy<0?-9:8);
            int i=a-(dx>0?3:0), j=b-(dy>0?3:0);
            g.fill(i,b,i+4,b+1,border); g.fill(a,j,a+1,j+4,border);
        }
        double t=pet.itemProgress();
        if (t<=0) return;
        // The icon flies along an arc. At rest it fits the mittens of the 48px source.
        double handX=x+n*(right ? 33 : 15)/48.0, handY=y+n*29/48.0;
        double cx=sx+(handX-sx)*t, cy=sy+(handY-sy)*t-4*t*(1-t)*Math.min(22,Math.abs(sy-handY)*.45+5);
        float side=(float)(16+(n*14.0/48-16)*t);
        var matrices=g.getMatrices();
        matrices.pushMatrix();
        try {
            matrices.translate((float)Math.round(cx-side*.5),(float)Math.round(cy-side*.5));
            matrices.scale(side/16f);
            g.drawItem(item,0,0);
        } finally { matrices.popMatrix(); }
    }

    private static void bubble(DrawContext g,TextRenderer font,Pet pet,int x,int y,int n,Text phrase,boolean chase) {
        var f=pet.field();
        var v=f.view();
        Text hint=chase ? Text.translatable("inventory_tsundere.hint").append(" "+(Pet.POKES-pet.pokesLeft())+"/"+Pet.POKES) : null;
        int widest=Math.max(phrase==null?0:font.getWidth(phrase),hint==null?0:font.getWidth(hint));
        int leftRoom=v.left()-(v.bookOpen()?184:0);
        int rightRoom=v.effects()?0:v.width()-v.left()-v.panelWidth();
        int sideWidth=Math.max(leftRoom,rightRoom)-14;
        // Normal layout, then narrower side caption, then just the progress indicator.
        for (int attempt=0;attempt<(chase?3:2);attempt++) {
            int wrap=attempt==0?widest:Math.min(widest,sideWidth);
            if (attempt==2) wrap=font.getWidth(hint);
            if (wrap<12 || (attempt==1 && wrap==widest)) continue;
            List<OrderedText> lines=new ArrayList<>(3);
            if (phrase!=null && attempt!=2) lines.addAll(font.wrapLines(phrase,wrap));
            int plain=lines.size();
            if (hint!=null) lines.addAll(font.wrapLines(hint,wrap));
            int w=8;
            for (var line:lines) w=Math.max(w,font.getWidth(line)+8);
            int h=6+(font.fontHeight+1)*lines.size()+(chase?4:0);
            int mid=x+(n-w)/2, side=y+(n-h)/2;
            int panelMid=Math.max(2,Math.min(v.width()-w-2,mid));
            int beside=Math.max(2,Math.min(v.height()-h-2,side));
            int[][] positions={{mid,y-h-3},{mid,y+n+3},{x+n+3,side},{x-w-3,side},
                    {v.left()+v.panelWidth()+4,beside},{leftRoom-w-4,beside},
                    {panelMid,v.top()-h-4},{panelMid,v.top()+v.panelHeight()+4},
                    {v.left()+v.panelWidth()+4,v.top()+2},{leftRoom-w-4,v.top()+2}};
            for (int[] pos:positions) {
                int a=pos[0], b=pos[1];
                if (!f.outsideWidgets(a,b,a+w,b+h)) continue;
                if (a<x+n && a+w>x && b<y+n && b+h>y) continue;
                g.fill(a+1,b,a+w-1,b+h,INK);
                g.fill(a,b+1,a+w,b+h-1,INK);
                g.fill(a+2,b,a+w-2,b+1,PINK);
                for (int i=0;i<lines.size();i++) {
                    var line=lines.get(i);
                    g.drawText(font,line,a+(w-font.getWidth(line))/2,b+4+i*(font.fontHeight+1),i<plain?CREAM:MINT,false);
                }
                if (chase) meter(g,pet,a+w/2,b+h-4);
                return;
            }
        }
        if (chase) meter(g,pet,x+n/2,y>6?y-5:y+n);
    }

    private static void meter(DrawContext g,Pet pet,int cx,int y) {
        for (int i=0;i<Pet.POKES;i++) {
            int a=cx-10+7*i;
            g.fill(a-1,y-1,a+6,y+3,INK);
            g.fill(a,y,a+5,y+2,i<Pet.POKES-pet.pokesLeft()?MINT:0xFF845577);
        }
    }
}
