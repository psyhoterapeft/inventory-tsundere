#!/usr/bin/env python3
"""Compile Sumi's five illustrated key poses into a 40-frame, pixel-perfect GUI atlas.

Requires Python >=3.10 and Pillow >=10.1. Re-run from any directory. The atlas and contact
sheet are checked in; building or running Minecraft does not require Python or Pillow.
"""
from __future__ import annotations

import argparse
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFont

ART = Path(__file__).resolve().parent
ATLAS = ART.parent / "src/main/resources/assets/inventory_tsundere/textures/gui/tsundere.png"
ICON = ATLAS.parent.parent / "icon.png"
SOURCE = ART / "keyposes-native.png"
PREVIEW = ART / "preview.png"
GIF = ART / "preview.gif"
CELL = 48
FOOT = 44
N = Image.Resampling.NEAREST
ROWS = ("idle", "run", "drag", "land", "pout")

INK = "#332039"
EYE = "#5b2946"
IRIS = "#a8496e"
LIGHT = "#ffe6ca"
SKIN = "#ffd0bd"
ROSE = "#e1909c"
PIN = "#ff96ba"
WHITE = "#fff0de"

def blank(size=(48, 48)):
    return Image.new("RGBA", size, (0, 0, 0, 0))

def draw_on(canvas, source, xy=(0, 0)):
    canvas.alpha_composite(source, dest=xy)

EYES = (((24,17),(29,16)), ((28,18),(32,17)), ((24,20),(30,18)),
        ((24,29),(29,28)), ((25,17),(30,16)))

def prepare():
    # Editable at native resolution in any pixel editor. The five 48px key poses
    # already share their footprint, limited palette and anchor on the pixel grid.
    src = Image.open(SOURCE).convert("RGBA")
    if src.size!=(48*5,48):
        raise ValueError(f"{SOURCE.name}: expected a single row of five 48px cells")
    return [src.crop((i*48,0,(i+1)*48,48)) for i in range(5)]

def face(src, pose, blink=0):
    p = src.copy()
    d = ImageDraw.Draw(p)
    for i, (x, y) in enumerate(EYES[pose]):
        if pose == 4 or blink == 2:
            d.line((x-1,y-1,x+1,y-1), fill=SKIN)
            d.line((x-1,y,x+1,y), fill=EYE)
            d.point((x+1,y-1), fill=INK)
            d.line((x-1,y+1,x+1,y+1),fill=SKIN)
        elif blink == 1:
            d.line((x-1,y-1,x+1,y-1), fill=SKIN)
            d.line((x-1,y,x+1,y), fill=EYE)
            d.point((x,y+1), fill=IRIS)
        else:
            d.line((x-1,y-1,x+1,y-1), fill=INK)
            d.point((x-1,y), fill=WHITE)
            d.point((x,y), fill=IRIS)
            d.point((x+1,y), fill=EYE)
            if i==0: d.point((x,y+1), fill="#cf758d")
    a,b=EYES[pose][0]
    d.point((a-2,b+2),fill=ROSE)
    if pose in (0, 3):
        d.point((a+3,b+2),fill="#af6377")
    if pose == 2:
        d.line((a+3,b+2,a+3,b+3),fill="#a15271")
    return p

def scale_anchored(im, w, h, dx=0, dy=0, pivot=(24,44)):
    """Resize the occupied silhouette, not the transparent margins. Pin a true pivot."""
    out=blank()
    bbox=im.getbbox()
    x,y,r,b=bbox
    cropped=im.crop(bbox); size=(round(cropped.width*w), round(cropped.height*h))
    resized=cropped.resize(size, N)
    at=(round(pivot[0]+(x-pivot[0])*w)+dx, round(pivot[1]+(y-pivot[1])*h)+dy)
    draw_on(out,resized,at)
    return out

def shift_rows(im, fn):
    """Integer-pixel deformations preserve clean nearest-neighbour detail."""
    out=blank()
    for y in range(48):
        dx,dy=fn(y)
        draw_on(out, im.crop((0,y,48,y+1)), (int(dx),y+int(dy)))
    return out

def joint_leg(d, hip, knee, ankle, toe, far=False):
    """Native-pixel articulated leg, knee sock and two-tone sneaker."""
    leg,lit = ("#b995ae","#d9bbc2") if far else ("#dcb6c0","#ffdfd3")
    boot,sole=("#503654","#aa8ba6") if far else ("#694567","#f8ded5")
    d.line([hip,knee,ankle],fill=INK,width=4)
    d.line([hip,knee,ankle],fill=leg,width=3)
    d.line([knee,ankle],fill=lit,width=2)
    d.line([(hip[0],hip[1]+1),(hip[0]+1,hip[1]+1)],fill="#d48b9b",width=1)
    ax,ay=ankle; tx,ty=toe
    # Toe silhouette changes with the tilt of each foot as weight transfers.
    d.line([(ax,ay),(tx,ty)],fill=INK,width=5)
    d.line([(ax,ay),(tx,ty)],fill=boot,width=3)
    d.line([(tx-1,ty),(tx,ty)],fill=sole,width=2)
    d.point((ax,ay-1),fill="#d7b5ca")

def running(base, n):
    # Two distinct load-bearing and two airborne poses. Both legs swap in z-order
    # over the gait; the hoodie overlaps the hips to keep all joints connected.
    dy = (0,0,-1,-2,0,0,-1,-2)[n]
    dx = (0,-1,-1,0,0,1,1,0)[n]
    swings = (0,1,0,-1,0,-1,0,1)
    upper = face(base[1],1)
    # Outline of the skirt/shorts, separating the photographed legs at their joints.
    mask=Image.new("L",(48,48),0)
    ImageDraw.Draw(mask).polygon([(0,0),(47,0),(47,31),(28,31),(28,33),
                                 (24,35),(22,35),(19,36),(17,34),(16,32),
                                 (0,32)],fill=255)
    upper.putalpha(ImageChops.multiply(upper.getchannel("A"),mask))
    # A one-pixel opposing shoulder/hood follow-through across the fabric.
    upper = shift_rows(upper,lambda y:
                       (swings[n] if 22<=y<=30 else 0,0))
    out=blank(); d=ImageDraw.Draw(out)
    # Screen coordinates for knees, ankles, and the light-coloured toe.
    fore = [
        ((28,36),(31,39),(34,39)), ((27,37),(29,41),(32,42)),
        ((24,37),(23,41),(26,42)), ((21,36),(18,39),(20,41)),
        ((19,35),(15,36),(15,39)), ((19,34),(14,32),(13,35)),
        ((22,35),(23,36),(26,37)), ((26,35),(30,37),(32,37)),
    ]
    rear = [
        ((18,35),(13,34),(12,37)), ((18,34),(15,31),(14,34)),
        ((21,35),(23,36),(25,37)), ((25,34),(29,36),(32,37)),
        ((27,36),(30,39),(33,39)), ((26,37),(28,41),(31,42)),
        ((23,37),(22,41),(25,42)), ((20,35),(16,38),(18,40)),
    ]
    joint_leg(d,(22+dx,33+dy),*rear[n],far=True)
    joint_leg(d,(24+dx,33+dy),*fore[n])
    draw_on(out,upper,(dx,dy))
    return out

def dragged(base,n):
    # The point of the grabbed hood stays fixed while the torso and shoes
    # lag by different amounts. Split below the shorts so the kicks oppose.
    im=face(base[2],2)
    if n in (3,4):
        # A tiny 'o' of indignation above the hoodie collar.
        im.putpixel((27,22),(147,61,97,255))
    sway=(0,1,2,1,0,-1,-2,-1)[n]
    kicks=(0,2,4,3,0,-2,-4,-3)
    out=blank()
    for y in range(34,48):
        offset=round((y-34)/10*kicks[n])
        seam = 25 if y<=34 else 24 if y<=36 else 22 if y<=38 else 21
        lift = round(max(0,y-34)/10 * min(2,abs(offset)))
        for x1,x2,delta,lift in ((0,seam,offset,lift if offset>0 else 0),
                                 (seam,48,-offset,lift if offset<0 else 0)):
            draw_on(out,im.crop((x1,y,x2,y+1)),(x1+sway+delta,y-lift))
    for y in range(35):
        offset=round(max(0,(y-6))/28*sway)
        draw_on(out,im.crop((0,y,48,y+1)),(offset,y))
    return out

def land(base,n):
    if n<3:
        p=scale_anchored(face(base[3],3,1 if n==1 else 0),
                         (1.01,1.10,1.04)[n], (1.08,.87,.94)[n])
    else:
        p=scale_anchored(face(base[0],0,1 if n in (3,6) else 0),
                         (1.08,.98,.98,1.03,1)[n-3], (.84,.99,1.04,.95,1)[n-3],
                         dy=(0,-1,-2,0,0)[n-3])
    d=ImageDraw.Draw(p)
    if n in (1,2,3):
        step=n-1
        for sign in (-1,1):
            x=24+sign*(13+2*step); y=42-step
            d.line((x,y,x+sign,y-1),fill=("#b57f9f","#edb9c9","#bfa9bf")[step])
            if n==2: d.point((x+sign*2,y+2),fill="#dab0bf")
    return p

def pout(base,n):
    # Anticipation -> turned-back shoulders -> eyebrow beat -> tiny backward glance.
    if n==0:
        return scale_anchored(face(base[0],0,1),1.04,.96)
    im=face(base[4],4)
    if n>=2:
        im=im.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    dx=(0,0,-1,-1,-1,-1,0,0)[n]
    h=(1,1.03,1.02,1,.97,.99,1.01,1)[n]
    im = scale_anchored(im,1,h,dx=dx)
    if n in (3,4,5):
        d=ImageDraw.Draw(im); x=37+(n==4);y=10+(n==3)
        for pair in ((0,0,1,1),(3,0,2,1),(0,3,1,2),(3,3,2,2)):
            d.line((x+pair[0],y+pair[1],x+pair[2],y+pair[3]),fill=PIN)
    return im

def idle(base,n):
    blink = (0,0,0,0,1,2,1,0)[n]
    im=face(base[0],0,blink)
    h=(1,1,1.025,1.025,1.025,1,.975,.975)[n]
    # Gentle sleeve/hair follow-through, leaving soles anchored.
    sway=(0,0,0,-1,-1,0,0,1)[n]
    im=shift_rows(im,lambda y:(sway if 12<=y<=17 or 27<=y<=32 else 0,0))
    return scale_anchored(im,1,h)

def frames():
    base=prepare()
    return [[f(base,i) for i in range(8)] for f in (idle,running,dragged,land,pout)]

def atlas(rows):
    sh=blank((48*8,48*5))
    for r,frames_ in enumerate(rows):
        for f,im in enumerate(frames_):
            draw_on(sh,im,(48*f,48*r))
    return sh

def mod_icon(rows):
    # Paint at 64px and scale 2x; shoulders cropped intentionally like an avatar.
    im = blank((64,64)); d=ImageDraw.Draw(im)
    def tile(m,r,c):
        lo=m;hi=63-m
        d.polygon([(lo+r,lo),(hi-r,lo),(hi,lo+r),(hi,hi-r),(hi-r,hi),
                   (lo+r,hi),(lo,hi-r),(lo,lo+r)],fill=c)
    tile(0,8,"#3d2842");tile(2,7,"#b77493");tile(4,6,"#d994aa")
    d.polygon([(6,11),(12,6),(44,6),(6,44)],fill="#efb2b9")
    d.line([(6,12),(12,6),(37,6)],fill="#ffd1ca",width=1)
    d.line([(28,57),(56,29)],fill="#c4819a",width=2)
    d.line([(40,57),(57,40)],fill="#c4819a",width=1)
    portrait=rows[0][0].crop((10,4,36,33)).resize((52,58),N)
    draw_on(im,portrait,(6,6))
    # Clip the bust against the tile instead of letting the collar break its frame.
    mask=blank((64,64))
    ImageDraw.Draw(mask).polygon([(8,0),(55,0),(63,8),(63,55),(55,63),
                                 (8,63),(0,55),(0,8)],fill="white")
    im.putalpha(ImageChops.multiply(im.getchannel("A"),mask.getchannel("A")))
    d=ImageDraw.Draw(im)
    for x,y in ((8,19),(53,18),(57,44)):
        d.line((x,y-2,x,y+2),fill="#ffe4d3")
        d.line((x-1,y,x+1,y),fill=WHITE)
    return im.resize((128,128),N)

def preview(rows,picks=(0,1,6,1,4)):

    # Deterministic contact sheet. Use Pillow's embedded font (no OS font dependencies).
    bg="#241c2b"; card="#34293b"; accent="#f0a3bc"; softer="#b8a6bd"; fill="#fff1e0"
    w,h=850,277; out=Image.new("RGB",(w,h),bg); d=ImageDraw.Draw(out)
    def label(x,y,t,col=fill,size=13):
        d.text((x,y),t,font=ImageFont.load_default(size=size),fill=col,stroke_width=0)
    label(26,18,"Sumi  /  Inventory Tsundere",fill,26)
    label(27,52,"ANIMATION NOTES  /  5 MOVES    /    40 FRAMES",accent,12)
    d.line((27,79,823,79),fill="#5c465a")
    titles=("Idle","Run","Picked up","Land","Pout")
    sub=("a slow blink","quick feet","a little kick","soft rebound","h-hmph!")
    for i,(title,caption,n) in enumerate(zip(titles,sub,picks)):
        x=26+161*i;y=97
        d.rounded_rectangle((x,y,x+153,y+150),radius=10,fill=card,outline="#554256")
        label(x+11,y+8,"0"+str(i+1),accent,10)
        p=rows[i][n].resize((96,96),N)
        out.paste(p,(x+29,y+9),p)
        d.line((x+12,y+106,x+141,y+106),fill="#503d51")
        label(x+12,y+110,title,fill,17);label(x+12,y+132,caption,softer,11)
    label(27,257,"Inventory Tsundere   /   Pixel sprite system",softer,10)
    return out

def animated_preview(rows):
    # A compact no-dither edition for the README; uses the same atlas frames
    # and state timers as the in-game sprite. One-shots hold before looping.
    out=Image.new("RGB",(295,64),"#261d2e"); d=ImageDraw.Draw(out)
    font=ImageFont.load_default(size=9); tags=("IDLE","RUN","HELD","LAND","POUT")
    for i,tag in enumerate(tags):
        x=i*59
        d.rounded_rectangle((x+1,1,x+57,62),radius=4,fill="#392d40")
        d.text((x+29,49),tag,fill="#f4ccdc",font=font,anchor="mt")
    # Use one palette across the entire animation so the static background
    # stays bit-identical and GIF deltas don't unexpectedly repaint it.
    colours=sorted({rgb for _,rgb in out.getcolors(maxcolors=512)}|
                   {(r,g,b) for row in rows for frame in row
                    for _,(r,g,b,a) in frame.getcolors() if a})
    assert len(colours)<=256
    palette=Image.new("P",(1,1))
    palette.putpalette([v for colour in colours for v in colour]+[0]*((256-len(colours))*3))
    seq=[]
    for t in range(0,2400,100):
        picks=((t//200)%8, (t//90)%8, (t//115)%8,
               min(7,(t%960)//60), min(7,(t%1440)//125))
        frame=out.copy()
        for i,n in enumerate(picks):
            p=rows[i][n];frame.paste(p,(i*59+5,1),p)
        seq.append(frame.quantize(palette=palette,dither=Image.Dither.NONE))
    seq[0].save(GIF,save_all=True,append_images=seq[1:],duration=100,loop=0,
                disposal=1,optimize=True)
                
def verify(rows, compiled):

    assert compiled.mode=="RGBA" and compiled.size==(384,240)
    assert {v for _,v in compiled.getchannel("A").getcolors()}=={0,255}
    for r,ims in enumerate(rows):
        assert len({im.tobytes() for im in ims})>=7,(ROWS[r],"insufficient motion")
        for i,im in enumerate(ims):
            x,y,z,t=im.getbbox()
            assert 0<x<z<48 and 0<y<t<48,(ROWS[r],i,im.getbbox())
            assert (z-x)>=18 and (t-y)>=22
            assert compiled.crop((48*i,48*r,48*i+48,48*r+48)).tobytes()==im.tobytes()
    # Standing and running feet must never cross the frame's support plane.
    for r in (0,1,3,4):
        assert all(im.getbbox()[3] <= FOOT+1 for im in rows[r]),ROWS[r]

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check",action="store_true",help="verify the committed atlas instead of writing")
    parser.add_argument("--preview",action="store_true",help="also rebuild the static and animated contact sheets in art/")
    args=parser.parse_args()
    rows=frames(); sheet=atlas(rows); verify(rows,sheet); icon=mod_icon(rows)
    if args.check:
        for path,expected in ((ATLAS,sheet),(ICON,icon)):
            with Image.open(path) as got:
                if got.mode!=expected.mode or got.size!=expected.size or got.tobytes()!=expected.tobytes():
                    raise SystemExit(f"Committed {path.name} differs; run python art/build_atlas.py")
        print("OK: 5 states × 8 frames, binary alpha, clear margins; atlas and icon match.")
        return
    ATLAS.parent.mkdir(parents=True,exist_ok=True)
    sheet.save(ATLAS,optimize=True)
    icon.save(ICON,optimize=True)
    if args.preview:
        preview(rows).save(PREVIEW,optimize=True)
        animated_preview(rows)
    print(f"Wrote {ATLAS.name}, 384×240, 40 frames.")

if __name__=="__main__":
    main()
