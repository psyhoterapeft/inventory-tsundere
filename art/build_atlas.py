#!/usr/bin/env python3
"""Compile Sumi's five illustrated key poses into three 136-frame, pixel-perfect GUI atlases.

Requires Python >=3.10 and Pillow >=10.1. Re-run from any directory. The atlas and contact
sheet are checked in; building or running Minecraft does not require Python or Pillow.
"""
from __future__ import annotations

import argparse
from pathlib import Path
from PIL import Image, ImageChops, ImageColor, ImageDraw, ImageFont

ART = Path(__file__).resolve().parent
ATLAS = ART.parent / "src/main/resources/assets/inventory_tsundere/textures/gui/tsundere.png"
ICON = ATLAS.parent.parent / "icon.png"
SOURCE = ART / "keyposes-native.png"
PREVIEW = ART / "preview.png"
GIF = ART / "preview.gif"
CELL = 48
FOOT = 44
N = Image.Resampling.NEAREST
ROWS = ("idle", "run", "drag", "land", "pout", "sneak", "snatch", "flee", "resist", "return", "celebrate",
        "sit", "nap", "wake", "heart", "tuck", "feint")
STYLES = ("classic", "star", "mint")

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

# Five fabric shades are common to both the key poses and articulated sleeves.
# Keep the skin, berry eyes, hair and surroundings out of these substitutions.
FABRIC = ("#765980", "#9677a1", "#b293bd", "#c4a4cc", "#dfc3dd")
PALETTES = {"star": ("#23315b", "#344481", "#425999", "#536caf", "#8d9ddd"),
            "mint": ("#624c91", "#7163ac", "#5dacb4", "#70d6c6", "#bcf7dd")}
PINS = {
    "star": ("....o....", "...oyo...", "...oyo...", "oooywyooo", ".oyyyyyo.", "..oygyo..", "..yy.yy..", ".yo...oy."),
    "mint": ("....oooo.", "...ommmo.", "..omwmo..", ".ommoo...", ".ommmmmo.", "...ommo..", "..omo....", ".mo......"),
}
PIN_COLORS = {"o":"#402943", "y":"#ffdc62", "w":"#fff7dd", "g":"#ed9448", "m":"#73ffe2"}

def dress(src, pose, style):
    """Paint the pin and seams before animation so they follow the body."""
    p=src.copy()
    d=ImageDraw.Draw(p)
    cx,cy=((30,10),(33,11),(31,13),(30,22),(31,11))[pose]
    d.rectangle((cx-2,cy-2,cx+2,cy+3),fill="#50304f")
    for j,row in enumerate(PINS[style]):
        for i,k in enumerate(row):
            if k!=".": d.point((cx-4+i,cy-3+j),fill=PIN_COLORS[k])
    # Each collar follows its own perspective, including the runner's lean.
    collar,hem=(((26,23),(26,32)), ((28,23),(22,31)), ((26,24),(26,31)),
                ((24,32),(23,40)), ((27,23),(26,32)))[pose]
    x,y=collar
    a,b=hem
    accent="#ffcb64" if style=="star" else "#8affdc"
    lining="#273368" if style=="star" else "#695298"
    d.line([(x-3,y),(x,y+3),(x+3,y)],fill=lining,width=2)
    d.line([(x-3,y),(x,y+3),(x+3,y)],fill=accent)
    d.line((x,y+3,a,b),fill=lining,width=2)
    if style=="star":
        d.line((a-4,b,a+3,b),fill=accent)
        for t in (0,.5,1):
            d.point((round(x+(a-x)*t),round(y+3+(b-y-3)*t)),fill="#fff2b0")
    else:
        d.line((x,y+3,a,b),fill="#c9ffea")
        d.rectangle((x,y+2,x+1,y+3),fill="#f7fcff")
        d.line((a-5,b-2,a-3,b),fill=lining)
        d.line((a+2,b,a+4,b-2),fill=lining)
    return p

def recolor(sheet,style):
    if style=="classic": return sheet
    palette={ImageColor.getrgb(k)+(255,): ImageColor.getrgb(v)+(255,)
             for k,v in zip(FABRIC,PALETTES[style])}
    out=sheet.copy()
    pixels=sheet.get_flattened_data() if hasattr(sheet,"get_flattened_data") else sheet.getdata()
    out.putdata([palette.get(px,px) for px in pixels])
    return out

def prepare(style="classic"):
    # Editable at native resolution in any pixel editor. The five 48px key poses
    # already share their footprint, limited palette and anchor on the pixel grid.
    src = Image.open(SOURCE).convert("RGBA")
    if src.size!=(48*5,48):
        raise ValueError(f"{SOURCE.name}: expected a single row of five 48px cells")
    base=[src.crop((i*48,0,(i+1)*48,48)) for i in range(5)]
    return base if style=="classic" else [dress(p,i,style) for i,p in enumerate(base)]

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

# The original five poses remain the editable source of truth. These new actions
# reuse their palette and silhouettes, with pixel joints added for the heist.
def sleeve(draw, shoulder, elbow, cuff, far=False):
    """Rounded, foreshortened hoodie sleeve with a two-tone ribbed cuff."""
    points=[shoulder,elbow,cuff]
    mid,lit=("#9677a1","#c4a4cc") if far else ("#c4a4cc","#dfc3dd")
    for fill,w in ((INK,7),("#765980",5),(mid,4)):
        draw.line(points,fill=fill,width=w,joint="curve")
        rad=w//2
        for x,y in points[1:]:
            draw.ellipse((x-rad,y-rad,x+rad,y+rad),fill=fill)
    x,y=elbow; a,b=cuff
    draw.line([(x-1,y-1),(a,b-1)],fill=lit,width=2)
    draw.line([(a-2,b+1),(a+1,b+1)],fill="#9677a1")
    draw.line([(a-1,b-1),(a+1,b-1)],fill="#fff0e8")
    draw.point((x,y-2),fill=lit)

def sparkle(d,x,y,step,colour="#ffcb82"):
    if step==0:
        d.point((x,y),fill=colour)
        return
    d.line((x,y-step,x,y+step),fill=colour)
    d.line((x-step,y,x+step,y),fill=colour)
    d.point((x,y),fill="#fff0e8")

def cradle(d,shift=0):
    # Empty envelope for the runtime's actual item: centre (33,29), 14×14.
    # The hands meet at the bottom of the same rectangle even as Sumi leans.
    sleeve(d,(27+shift,25),(35,33),(39,32),far=True)
    sleeve(d,(19+shift,26),(21+shift,32),(29,34))
    d.line((28,32,31,32),fill="#fff0e8")
    d.line((30,34,32,34),fill=SKIN)

def sneak(base,n):
    # Tiptoe: lower the torso and look from side to side. The two tip-toes
    # alternate instead of translating a single, static crouch along the rail.
    bob=(0,1,1,0,0,1,1,0)[n]
    im=face(base[0],0,1 if n in (2,3,4) else 0)
    upper=im.crop((0,0,48,35))
    out=blank();d=ImageDraw.Draw(out)
    for far in (True,False):
        phase=(n+4*int(far))%8
        stride=(-4,-3,-1,2,4,3,0,-2)[phase]
        lift=(0,1,3,2,0,0,0,0)[phase]
        x=22 if far else 25
        joint_leg(d,(x,35+bob),(x+3+stride//2,38+bob-lift),
                  (x+stride,41-lift),(x+stride+2,42-lift),far)
    # Lean from the shoulders rather than rotating the image off the pixel grid.
    for y in range(35):
        draw_on(out,upper.crop((0,y,48,y+1)),((35-y)//8,y+2+bob))
    sleeve(d,(21,28+bob),(17,31+bob),(20,34+bob))
    sleeve(d,(29,27+bob),(33,29+bob),(34,25+bob),far=True)
    for i in range(1+(n//2)%3):
        x=35+i*4
        d.rectangle((x,8-i,x+1,9-i),fill="#ffacc1")
    return out

def snatch(base,n):
    # Knees bend -> a long sleeve darts out -> the item settles against the chest.
    squat=(.88,.75,.78,.85,.98,1.03,1,.97)[n]
    dx=(0,-1,1,2,1,-1,-1,0)[n]
    out=scale_anchored(face(base[0],0,1 if n==1 else 0),1,squat,dx)
    d=ImageDraw.Draw(out)
    if n<4:
        a=(27,28,34,38)[n];b=(33,35,34,30)[n]
        sleeve(d,(21+dx,44-round(18*squat)),(23+dx,33),(a,b))
    else:
        cradle(d,dx)
    if n in (1,2,3):
        d.line((35,35-n,39,35-n),fill="#ffacc1")
        d.line((37,37-n,41,37-n),fill=WHITE)
    if n>=3:
        sparkle(d,39,18-(n-3),(1,3,2,1,0)[n-3])
    return out

def flee(base,n):
    # Getaway silhouette: lean away from the held object, hug it, kick up dust.
    out=blank()
    draw_on(out,running(base,n),(-3,0))
    d=ImageDraw.Draw(out);cradle(d,-2)
    for offset in (0,4):
        phase=(n+offset)%8
        if phase<4:
            x=9-phase; y=24+offset
            d.line((x-2,y,x+2,y),fill="#c4a4cc")
            d.point((x-3,y),fill="#765980")
    t=n%4
    if t<3:
        sparkle(d,10-2*t,41-t,1 if t==1 else 0,colour="#dfc3dd")
    # Sweat bead, intentionally cool against the berry and lilac palette.
    x=11-t; y=10+t
    d.polygon([(x,y),(x-1,y+2),(x,y+3),(x+1,y+2)],fill="#75cadd")
    d.point((x,y+1),fill=WHITE)
    return out

def resist(base,n):
    # Brace the feet in opposite directions and let the shoulders wobble. Her
    # hands stay pinned to the item; the eyebrows and anger flashes do the acting.
    shake=(-1,-3,1,-2,2,-1,0,0)[n]
    im=face(base[4],4)
    out=blank();d=ImageDraw.Draw(out)
    joint_leg(d,(26,34),(28,38),(30,41),(32,42),True)
    joint_leg(d,(23,34),(20,37),(17,41),(19,42))
    for y in range(35):
        draw_on(out,im.crop((0,y,48,y+1)),(round(shake*(35-y)/31)-1,y+1))
    cradle(d,shake//2)
    x,y=10+shake,11+(n%2)
    for i,j in ((-1,-1),(1,-1),(-1,1),(1,1)):
        d.line([(x+i*3,y+j),(x+i,y+j),(x+i,y+j*3)],fill=PIN,width=1)
    if n in (1,3,5):
        d.line((34,39,37,42),fill="#f094b3")
        d.line((36,38,40,39),fill="#ffe6d4")
    return out

def give_back(base,n):
    # One last squeeze, slow offer, then look down and draw the cuffs back.
    out=scale_anchored(face(base[0],0,(1,0,0,0,2,2,1,0)[n]),1,
                       (.97,.98,1,1.01,1,.98,.95,1)[n],dx=(0,0,1,1,0,-1,-1,0)[n])
    d=ImageDraw.Draw(out)
    x=(29,30,32,35,36,33,26,21)[n];y=(33,32,32,32,32,32,32,31)[n]
    sleeve(d,(28,25),(31,29),(min(39,x+5),y-2),True)
    sleeve(d,(19,26),(21+(x-21)//3,32),(x,y))
    if n in (2,3,4,5,6):
        sparkle(d,38+n//2,22-n,(1,2,2,1,0)[n-2],colour="#ffe6d4")
    if n in (4,5,6):
        d.line((20,19+(n==6),23,19+(n==6)),fill="#f094b3")
    return out

def celebrate(base,n):
    # Round off the exchange with an actual little jump and a two-handed cheer.
    lift=(0,-3,1,4,5,3,-2,0)[n]
    excitement=(0,1,3,5,6,5,2,0)[n]
    h=(1,.88,.97,.97,.95,.97,.92,1)[n]
    out=scale_anchored(face(base[0],0,2 if n in (3,4,5) else 0),1,h,
                       dy=-max(0,lift))
    if n in (0,7):
        if n==7: sparkle(ImageDraw.Draw(out),37,10,1,colour=PIN)
        return out
    d=ImageDraw.Draw(out)
    for sign in (-1,1):
        cy=26-max(lift,0)
        sleeve(d,(24+5*sign,cy),(24+9*sign,cy+4-excitement),
               (24+(9+excitement//2)*sign,cy+5-2*excitement),sign==1)
    if n in (2,3,4,5,6):
        # Pixel heart rises free of the hair; the small stars trail its motion.
        x=37+n//3;y=13-n
        for j,row in enumerate(("0110110","1111111","1111111","0111110","0011100","0001000")):
            for i,on in enumerate(row):
                if on=='1': d.point((x+i,y+j),fill=PIN if j<3 else "#cd6b87")
        d.point((x+1,y+1),fill=WHITE)
        sparkle(d,9-(n%3),17-n,(1,2,1,2,0)[n-2],colour="#ffcb82")
        sparkle(d,7,30-n,1,colour="#82dcd7")
    return out


def sit(base,n,tucked=False):
    """A low perch with swinging sneakers, or arms folded over raised knees."""
    out=blank()
    d=ImageDraw.Draw(out)
    bob=(0,0,-1,-1,-1,0,0,0)[n]
    kick=(0,1,2,1,0,-1,-2,-1)[n]
    upper=face(base[0],0,(0,0,0,1,2,1,0,0)[n]).crop((0,0,48,35))
    draw_on(out,upper,(-2,8+bob))
    if tucked:
        joint_leg(d,(24,40),(31,31),(34,40),(37,42),True)
        joint_leg(d,(20,40),(26,32),(29,41),(32+kick,42))
        sleeve(d,(26,33+bob),(33,33+bob),(31,34+bob),True)
        sleeve(d,(17,34+bob),(22,37+bob),(28,35+bob))
        # A tiny star floats off the clasp while both hands keep warm.
        sparkle(d,36,19-n, (0,1,2,1,0,1,1,0)[n])
    else:
        joint_leg(d,(24,39),(31,37),(34,40-kick//2),(37,41-kick//2),True)
        joint_leg(d,(20,39),(26,38),(27+kick,41),(30+kick,42))
        sleeve(d,(17,33+bob),(15,38),(14,41))
        sleeve(d,(26,33+bob),(28,35+bob),(31,35+bob),True)
    return out

def tuck(base,n):
    return sit(base,n,True)

def nap(base,n):
    # Rotate on the pixel grid, tuck the head into a sleeve and lift the
    # shoulders one pixel per breath. The crescent still reads when mirrored.
    out=blank()
    d=ImageDraw.Draw(out)
    dy=(0,0,-1,-1,-2,-1,-1,0)[n]
    joint_leg(d,(31,35),(36,33+dy),(39,40),(41,42),True)
    joint_leg(d,(30,37),(35,38),(32,41),(36,42))
    d.ellipse((17,27+dy,34,43),fill=INK)
    d.ellipse((18,28+dy,33,42),fill="#9677a1")
    d.arc((18,28+dy,33,42),190,345,fill="#dfc3dd",width=2)
    head=face(base[0],0,2).crop((10,4,36,22)).transpose(Image.Transpose.ROTATE_90)
    draw_on(out,head,(6,19))
    sleeve(d,(28,33+dy),(26,39),(19,41))
    d.line((15,43,23,43),fill="#765980")
    x=27
    y=11+dy
    d.ellipse((x,y,x+8,y+8),fill="#ffda88")
    d.ellipse((x+3,y-1,x+9,y+5),fill=(0,0,0,0))
    sparkle(d,22,18-n,(0,1,1,2,1,1,0,0)[n],colour="#ffe8b2")
    sparkle(d,39,20+dy,(2,1,0,0,0,1,1,2)[n],colour="#d8cee9")
    return out

def wake(base,n):
    if n==0: return nap(base,0)
    if n==1: return sit(base,4,True)
    if n==2: return sit(base,5)
    h=(.90,.98,1.04,1.01,1)[n-3]
    out=scale_anchored(face(base[0],0,2 if n in (3,4) else 0),1,h)
    d=ImageDraw.Draw(out)
    if n<7:
        up=(4,9,13,6)[n-3]
        for side in (-1,1):
            sleeve(d,(24+side*5,27),(24+side*9,29-up//2),(24+side*13,29-up),side>0)
        sparkle(d,38,12-(n-3),(1,2,2,0)[n-3])
    return out

def quiet_heart(base,n):
    # At low health, a gentle reminder without extra text, sound or a jump.
    out=face(base[0],0,(0,1,2,2,2,1,0,0)[n])
    d=ImageDraw.Draw(out)
    dy=(1,1,0,0,-1,-1,0,1)[n]
    sleeve(d,(28,26),(30,31),(27,28+dy),True)
    sleeve(d,(19,26),(20,31),(23,28+dy))
    x=33+n//3
    y=17-n
    for j,row in enumerate(("..oo..oo..",".oppooppo.","opwppppppo","oppppppppo",
                            ".oppppppo.","..orrrro..","...orro...","....oo....")):
        for i,k in enumerate(row):
            if k!=".": d.point((x+i,y+j),fill={"o":INK,"p":PIN,"w":WHITE,"r":"#df668b"}[k])
    sparkle(d,39,28-n,(0,1,0,0,1,2,1,0)[n],colour=PIN)
    return out

def feint(base,n):
    # A too-early white flag, still holding tight to the icon in the other hand.
    out=face(base[0],0,(0,1,2,2,1,0,0,0)[n])
    d=ImageDraw.Draw(out)
    sleeve(d,(28,25),(35,33),(39,32),True)
    x=(13,11,9,9,11,10,12,14)[n]
    y=(31,27,24,22,22,23,27,30)[n]
    d.line((x,y-14,x,y+2),fill=INK,width=2)
    d.line((x,y-13,x,y+2),fill="#ffcb82")
    wobble=(0,-1,0,1,0,-1,1,0)[n]
    d.polygon([(x-7,y-14+wobble),(x-1,y-14),(x-1,y-8),(x-7,y-8+wobble)],
              fill="#fff9ee",outline=INK)
    d.line((x-6,y-9+wobble,x-2,y-9),fill="#d8cee9")
    sleeve(d,(19,26),(16,30),(x,y))
    if n in (5,6): sparkle(d,37,11,n-4)
    return out

def frames(style="classic"):
    base=prepare(style)
    animators=(idle,running,dragged,land,pout,sneak,snatch,flee,resist,give_back,celebrate,
               sit,nap,wake,quiet_heart,tuck,feint)
    return [[recolor(f(base,i),style) for i in range(8)] for f in animators]

def atlas(rows):
    sh=blank((48*8,48*len(ROWS)))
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

def showcase(rows,r,n):
    """README-only example: the in-game overlay uses an item from the hotbar."""
    p=rows[r][n].copy()
    if r in (7,8,16) or (r==6 and n>=3) or (r==9 and n<=4):
        # A made-up trinket instead of a vanilla texture. It is never in the atlas.
        x=33; y=29
        if r==6: x+=(4,2,1,0,0)[n-3]
        if r==9: x+=n; y-=max(0,n-2)
        d=ImageDraw.Draw(p)
        d.polygon([(x-6,y-2),(x-4,y-5),(x+3,y-5),(x+6,y-2),(x,y+6)],fill=INK)
        d.polygon([(x-5,y-2),(x-3,y-4),(x+2,y-4),(x+5,y-2),(x,y+4)],fill="#329098")
        d.polygon([(x-2,y-2),(x+2,y-2),(x,y+4)],fill="#64e0d1")
        d.line((x-4,y-2,x+4,y-2),fill="#91f3d9")
        d.point((x-2,y-3),fill=WHITE)
        d.point((x-3,y-2),fill=WHITE)
    return p

def preview(rows,picks=(0,1,6,1,4,4,4,2,3,3,4,3,3,5,4,3,4)):
    # Three families of actions: the regulars, a caper, and the little secrets.
    bg="#211928"; card="#34293b"; accent="#f0a3bc"; softer="#c6b6cb"; fill="#fff1e0"
    w,h=984,674; out=Image.new("RGB",(w,h),bg); d=ImageDraw.Draw(out)
    def label(x,y,t,col=fill,size=13):
        d.text((x,y),t,font=ImageFont.load_default(size=size),fill=col,stroke_width=0)
    label(26,15,"Sumi  /  Inventory Tsundere",fill,26)
    label(27,50,"MOTION SHEET     17 MOVES    /    136 FRAMES PER OUTFIT",accent,12)
    d.rounded_rectangle((803,22,954,57),radius=15,fill="#453048")
    label(821,32,"FABRIC    /    0.4.0",fill,13)
    titles=("Idle","Run","Picked up","Land","Pout","Sneak","Snatch","Flee",
            "Resist","Give back","Celebrate","Perch","Nap","Wake","Heart","Cozy","White flag")
    sub=("a slow blink","quick feet","a little kick","soft rebound","h-hmph!",
         "on tiptoe","just borrowing","loot in hand","not so fast!","a shy offer","you win!",
         "swinging feet","moonlit dreams","on watch!","take care","knees tucked","only kidding!")
    for label_,y0,count,offset,tint in (("BY THE INVENTORY",81,5,0,accent),
                                      ("THE HOTBAR HEIST",273,6,5,"#91e5d7"),
                                      ("LITTLE SECRETS",465,6,11,"#ffda88")):
        label(27,y0,label_,tint,11)
        d.line((160,y0+7,w-27,y0+7),fill="#594356")
        for slot in range(count):
            i=slot+offset; pitch=(w-48)//count; x=27+pitch*slot; y=y0+24
            right=x+pitch-8
            d.rounded_rectangle((x,y,right,y+148),radius=10,fill=card,outline="#554256")
            label(x+11,y+8,f"{i+1:02d}",tint,10)
            style="classic" if i<5 or i==11 else ("mint" if i<11 or i==16 else "star")
            p=showcase(rows[style],i,picks[i]).resize((96,96),N)
            out.paste(p,((x+right)//2-48,y+6),p)
            d.line((x+11,y+102,right-11,y+102),fill="#503d51")
            label(x+11,y+106,titles[i],fill,17);label(x+11,y+128,sub[i],softer,11)
    label(27,652,"48 x 48 px    /    Classic, Mint and Star    /    Demo gem shown in place of your hotbar item.",softer,11)
    return out

def animated_preview(rows):
    # A compact no-dither edition. The GIF samples gameplay timings every 100 ms.
    bg="#261d2e"; out=Image.new("RGB",(354,196),bg); d=ImageDraw.Draw(out)
    font=ImageFont.load_default(size=9)
    tags=("IDLE","RUN","HELD","LAND","POUT","SNEAK","SNATCH","FLEE","RESIST","RETURN","CHEER",
          "PERCH","NAP","WAKE","HEART","COZY","FEINT")
    by_row=[rows["classic" if i<5 or i==11 else ("mint" if i<11 or i==16 else "star")]
            for i in range(len(ROWS))]
    starts=[]
    for i,tag in enumerate(tags):
        x,y=(30+i*59,0) if i<5 else (((i-5)%6)*59,66 if i<11 else 132)
        starts.append((x+5,y+1))
        d.rounded_rectangle((x+1,y+1,x+57,y+62),radius=4,fill="#392d40")
        d.text((x+29,y+49),tag,fill="#f4ccdc" if i<5 else "#91e5d7",font=font,anchor="mt")
    # Use one palette across the entire animation so the static background
    # stays bit-identical and GIF deltas don't unexpectedly repaint it.
    out=out.quantize(colors=64,dither=Image.Dither.NONE).convert("RGB")
    colours=sorted({rgb for _,rgb in out.getcolors(maxcolors=512)}|
                   {(r,g,b) for i in range(len(ROWS)) for j in range(8)
                    for _,(r,g,b,a) in showcase(by_row[i],i,j).getcolors() if a})
    assert len(colours)<=256
    palette=Image.new("P",(1,1))
    palette.putpalette([v for colour in colours for v in colour]+[0]*((256-len(colours))*3))
    seq=[]
    for t in range(0,1600,100):
        picks=((t//200)%8, (t//90)%8, (t//115)%8,
               min(7,(t%960)//60), min(7,t//125), (t//100)%8,
               min(7,(t%800)//60),(t//85)%8,min(7,(t%800)//60),
               min(7,(t%800)//80), (t//100)%8, (t//200)%8, (t//200)%8,
               min(7,(t%800)//75), (t//200)%8, (t//200)%8, min(7,(t%800)//60))
        frame=out.copy()
        for i,n in enumerate(picks):
            p=showcase(by_row[i],i,n);frame.paste(p,starts[i],p)
        seq.append(frame.quantize(palette=palette,dither=Image.Dither.NONE))
    seq[0].save(GIF,save_all=True,append_images=seq[1:],duration=100,loop=0,
                disposal=1,optimize=True)


def verify(rows, compiled):

    assert len(rows)==len(ROWS) and all(len(row)==8 for row in rows)
    assert compiled.mode=="RGBA" and compiled.size==(384,48*len(ROWS))
    assert {v for _,v in compiled.getchannel("A").getcolors()}=={0,255}
    for r,ims in enumerate(rows):
        assert len({im.tobytes() for im in ims})>=7,(ROWS[r],"insufficient motion")
        for i,im in enumerate(ims):
            x,y,z,t=im.getbbox()
            assert 0<x<z<48 and 0<y<t<48,(ROWS[r],i,im.getbbox())
            assert (z-x)>=18 and (t-y)>=22
            assert 100 < im.getchannel("A").histogram()[255] < 1700
            assert compiled.crop((48*i,48*r,48*i+48,48*r+48)).tobytes()==im.tobytes()
    # Standing and running feet must never cross the frame's support plane.
    for r in range(len(ROWS)):
        assert all(im.getbbox()[3] <= FOOT+1 for im in rows[r]),ROWS[r]

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check",action="store_true",help="verify the committed atlas instead of writing")
    parser.add_argument("--preview",action="store_true",help="also rebuild the static and animated contact sheets in art/")
    args=parser.parse_args()
    poses={style:frames(style) for style in STYLES}
    files={ICON:mod_icon(poses["classic"])}
    for style,rows in poses.items():
        sheet=atlas(rows)
        verify(rows,sheet)
        files[ATLAS if style=="classic" else ATLAS.with_stem("tsundere_"+style)]=sheet
    if args.check:
        for path,expected in files.items():
            with Image.open(path) as got:
                if got.mode!=expected.mode or got.size!=expected.size or got.tobytes()!=expected.tobytes():
                    raise SystemExit(f"Committed {path.name} differs; run python art/build_atlas.py")
        print("OK: 3 outfits × 17 states × 8 frames, binary alpha, clear margins; atlases and icon match.")
        return
    ATLAS.parent.mkdir(parents=True,exist_ok=True)
    for path,im in files.items(): im.save(path,optimize=True)
    if args.preview:
        preview(poses).save(PREVIEW,optimize=True)
        animated_preview(poses)
    print("Wrote 3 atlases at 384×816, 136 frames each.")

if __name__=="__main__":
    main()
