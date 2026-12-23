"""Original Agartha 0.9 entity and item pixel art. Run from repository: python tools/FaunaArt.py.
UV boxes correspond exactly to FaunaRenderers.java and 64x32 logical humanoid UV at 2x.
No imports of commercial or vanilla images; only authored pixel palettes and deterministic patterns.
The generator refuses to replace output files unless --replace is explicitly requested.
"""
from argparse import ArgumentParser
from pathlib import Path
from PIL import Image, ImageDraw

def col(h):
    if isinstance(h, tuple):
        return h
    h=h.lstrip("#")
    return tuple(int(h[i:i+2],16) for i in range(0,len(h),2)) + ((255,) if len(h)==6 else ())

def shade(c,k):
    r,g,b,a=col(c)
    return (max(0,min(255,r+k)),max(0,min(255,g+k)),max(0,min(255,b+k)),a)

def speck(x,y,n=0):
    return ((x*137+y*67+n*97)^(x*11+y*31+n*17))%23

class Atlas:
    def __init__(self,w,h,scale=1):
        self.w=w; self.h=h; self.s=scale
        self.img=Image.new("RGBA",(w*scale,h*scale),(0,0,0,0))
        self.occupied=set()
    @staticmethod
    def faces(u,v,w,h,d):
        # Minecraft ModelPart.Cube layout, top = the physical upper face (minimum model Y).
        return {
            "top":(u+d,v,w,d), "bottom":(u+d+w,v,w,d),
            "west":(u,v+d,d,h), "front":(u+d,v+d,w,h),
            "east":(u+d+w,v+d,d,h), "back":(u+2*d+w,v+d,w,h)}
    def box(self,u,v,w,h,d,style,allow_alpha=False):
        for face,(fx,fy,fw,fh) in self.faces(u,v,w,h,d).items():
            if fx<0 or fy<0 or fx+fw>self.w or fy+fh>self.h:
                raise ValueError(f"UV outside {self.w}x{self.h}: {face} {(fx,fy,fw,fh)}")
            for y in range(fh*self.s):
                for x in range(fw*self.s):
                    p=(fx*self.s+x,fy*self.s+y)
                    if p in self.occupied:
                        raise ValueError(f"Overlapping UV rectangle at {p}")
                    self.occupied.add(p)
                    c=col(style(face,x,y,fw*self.s,fh*self.s))
                    if not allow_alpha and c[3]!=255:
                        raise ValueError(f"Unexpected transparent face {face} at {p}")
                    self.img.putpixel(p,c)
        return self

ICE="#EDF5FF"
FROST="#DCE8F4"
SILVER="#9DAEC9"
BLUE="#91DDF5"
TEAL="#57FFD2"
TURQUOISE="#5DABC8"
NAVY="#172344"
NIGHT="#2D4068"
DUSK="#7354B8"
GOLD="#F5C454"
OCHRE="#B3894B"
CREAM="#F8F1DB"
DARK="#101827"

def animal_fur(face,x,y,w,h,base=FROST,lower=ICE,upper=SILVER,mark=BLUE,n=0):
    if face=="top": c=upper
    elif face=="bottom": c=lower
    elif face=="front": c=lower if y>h//2 else base
    elif face=="back": c=base
    else:
        c=upper if y<h//4 else base if y<3*h//4 else lower
        if y==h//2 and (x+n)%5 in (0,1): c=mark
    return shade(c,4 if speck(x,y,n)==0 else -5 if speck(x,y,n)==2 else 0)

def fox_head(face,x,y,w,h):
    if face=="front":
        if y in (2,3) and x in (1,w-2): return DARK
        if y==2 and x in (2,w-3): return GOLD
        if y>=h-2 and x in (0,1,w-2,w-1): return ICE
        if y==0 and x in (2,w-3): return BLUE
    return animal_fur(face,x,y,w,h,FROST,ICE,SILVER,BLUE,1)

def fox_muzzle(face,x,y,w,h):
    if face=="front" and y==0 and x in (1,2): return DARK
    if face=="front" and y==1 and x in (1,2): return NIGHT
    return ICE if face in ("bottom","front") else FROST

def fox_ear(face,x,y,w,h):
    if face=="front" and x==w//2 and 0<y<h-1: return NIGHT
    if y==0: return BLUE
    return SILVER if face=="back" else FROST

def fox_leg(face,x,y,w,h):
    return NIGHT if face=="bottom" or y>=h-2 else (SILVER if y==h-3 else FROST)

def fox_tail(face,x,y,w,h):
    if face in ("west","east","top") and x%5 in (0,1): return BLUE
    return animal_fur(face,x,y,w,h,FROST,ICE,SILVER,TEAL,3)

def fox_tip(face,x,y,w,h):
    return TEAL if (x+y)%5==0 else (BLUE if face!="bottom" else ICE)

def polar_fox():
    a=Atlas(64,64)
    a.box(0,0,8,6,7,fox_head).box(32,0,4,3,4,fox_muzzle).box(48,0,3,4,2,fox_ear)
    a.box(0,16,7,6,13,lambda *p:animal_fur(*p, base=FROST,lower=ICE,upper=SILVER,mark=BLUE,n=2))
    a.box(0,38,3,6,3,fox_leg).box(14,38,4,4,10,fox_tail).box(44,38,3,3,5,fox_tip)
    return a.img

def deer_body(face,x,y,w,h):
    c=animal_fur(face,x,y,w,h,FROST,ICE,SILVER,BLUE,4)
    if face in ("west","east") and y in (2,4,5) and (x+2*y)%7 in (1,2):
        return BLUE if (x+y)%4 else GOLD
    return c

def deer_head(face,x,y,w,h):
    if face in ("west","east") and y==2:
        near_front=w-3 if face=="west" else 2
        if x==near_front: return DARK
        if x==near_front+(1 if face=="west" else -1): return GOLD
    if face=="front" and y==1 and x==w//2: return GOLD
    return animal_fur(face,x,y,w,h,FROST,ICE,SILVER,BLUE,5)

def deer_muzzle(face,x,y,w,h):
    if face=="front" and y<=1 and x in (1,w-2): return DARK
    return SILVER if y==0 else FROST

def deer_ear(face,x,y,w,h):
    if face in ("front","west","east") and 0<y<h-1 and x==w//2: return TURQUOISE
    return FROST if y>0 else ICE

def deer_leg(face,x,y,w,h):
    if face=="bottom" or y>=h-2: return NIGHT
    if face not in ("top","bottom") and y==h-3: return OCHRE
    return FROST if (x+y)%7 else SILVER

def antler(face,x,y,w,h):
    if face=="top": return GOLD
    if y<=1: return ICE
    if face=="bottom": return TURQUOISE
    return BLUE if x%2==0 else TEAL

def aurora_deer():
    a=Atlas(128,64)
    a.box(0,0,12,10,18,deer_body)
    a.box(62,0,6,10,7,lambda *p:animal_fur(*p,base=FROST,lower=ICE,upper=SILVER,mark=TEAL,n=7))
    a.box(90,0,7,6,9,deer_head).box(90,16,5,3,4,deer_muzzle).box(110,16,2,5,4,deer_ear)
    a.box(0,30,4,14,4,deer_leg).box(18,30,2,8,2,antler).box(28,30,1,5,1,antler).box(34,30,2,4,2,antler)
    a.box(44,30,4,4,4,lambda *p:animal_fur(*p,base=FROST,lower=ICE,upper=BLUE,mark=GOLD,n=1))
    return a.img

def whale_skin(kind,face,x,y,w,h):
    # Deep blue dorsal facets, luminous broad flanks and pale ventral pleats readable from below.
    if face=="top":
        if abs(x-w/2)<1: return NAVY
        c=NIGHT if abs(x-w/2)>w*.28 else "#435D84"
        if y%11==3 and x in (w//4,3*w//4): c=BLUE
        return c
    if face=="bottom":
        if kind in ("body","nose") and (abs(x-w*.26)<1.2 or abs(x-w*.74)<1.2): return TURQUOISE
        if kind=="body" and y%8==0 and 4<x<w-4: return SILVER
        return CREAM if x%5!=0 else ICE
    if face in ("west","east"):
        if kind=="nose":
            eye=w-3 if face=="west" else 2
            if y in (3,4) and abs(x-eye)<=1: return DARK if (x+y)%2 else GOLD
            if y==h-3 and x>1 and x<w-1: return NIGHT
        if y<h*.24: return NIGHT
        if y<h*.40: return "#6986AA"
        if y<h*.57: return BLUE if (x//7)%3!=1 else TEAL
        if y<h*.72: return "#C5DDEC"
        if y<h*.9: return ICE
        return SILVER
    if face=="front" and kind=="snout" and y==h-2 and 1<x<w-2: return DARK
    return NIGHT if y<h*.30 else BLUE if y<h*.53 else ICE

def whale_fin(face,x,y,w,h):
    # The flipper's broad color bands persist under downsampling unlike tiny spots.
    if face=="bottom": return ICE if x%5>1 else TURQUOISE
    if face=="top":
        if x in range(max(0,w//3-1),w//3+2): return TEAL
        if x in range(max(0,2*w//3-1),2*w//3+2): return BLUE
        return NIGHT
    return BLUE if y>0 else NAVY

def cloud_whale():
    a=Atlas(256,128)
    for u,v,w,h,d,kind in [(0,0,22,14,40,"body"),(128,0,20,11,12,"nose"),(192,0,14,8,6,"snout"),
                           (128,25,14,9,10,"tail"),(178,25,8,6,12,"tail")]:
        a.box(u,v,w,h,d,lambda face,x,y,w,h,k=kind:whale_skin(k,face,x,y,w,h))
    a.box(236,0,3,5,7,whale_fin).box(0,56,15,3,8,whale_fin)
    a.box(48,56,14,3,12,whale_fin).box(102,56,7,2,7,whale_fin)
    return a.img

ROLES={
    "smith":      dict(cloth="#DCE8F4",dark="#29354C",trim="#B3894B",accent="#E88F53",hair="#6F4830",skin="#DDA783",apron="#75543B"),
    "archivist":  dict(cloth="#514777",dark="#172344",trim="#F5C454",accent="#A7B7F9",hair="#5B4D48",skin="#C99171",apron="#30345C"),
    "gardener":   dict(cloth="#7CB5A9",dark="#284A4F",trim="#CBB27A",accent="#57FFD2",hair="#8B5936",skin="#F1C09A",apron="#457C70"),
    "guard":      dict(cloth="#EDF5FF",dark="#344A6A",trim="#F5C454",accent="#91DDF5",hair="#29354C",skin="#C98F6F",apron="#9DAEC9"),
    "astronomer": dict(cloth="#344C84",dark="#172344",trim="#F5C454",accent="#91DDF5",hair="#59677D",skin="#D6A181",apron="#24345B"),
    "alchemist":  dict(cloth="#7C6899",dark="#403855",trim="#D6B87A",accent="#57FFD2",hair="#634637",skin="#E0B38D",apron="#4C536C"),
    "trader":     dict(cloth="#A1B5CA",dark="#333D53",trim="#F5C454",accent="#D69D60",hair="#463B35",skin="#C48C68",apron="#8B674A"),
}

def resident_head(role,p,face,x,y,w,h):
    skin=p["skin"]; hair=p["hair"]
    if face in ("top","back"): return shade(hair,10 if speck(x,y,6)<3 else -5)
    if face in ("west","east"):
        if y<h*.26 or (x>=w*0.52 if face=="west" else x<w*.48): return shade(hair,6 if speck(x,y,7)==0 else -3)
        return shade(skin,-9 if y>h*.7 else 0)
    if face=="bottom": return shade(skin,-17)
    # Face is 16x16 pixels at 2x. Hairline, brows, eyes, nose, mouth and cheeks.
    if y<3+(1 if x in (0,1,14,15) else 0): return shade(hair,8 if speck(x,y,8)==0 else 0)
    if x in (0,15) and y<9: return hair
    if y==6 and (2<=x<=5 or 10<=x<=13): return hair
    if y in (7,8) and (2<=x<=5 or 10<=x<=13):
        if x in (4,11): return DARK
        if x in (3,12): return p["accent"]
        return ICE
    if role=="archivist" and y in (6,9) and (2<=x<=5 or 10<=x<=13): return NIGHT
    if role=="archivist" and y==7 and 6<=x<=9: return NIGHT
    if y==10 and x in (7,8): return shade(skin,-18)
    if y==12 and 6<=x<=9: return "#A66C57"
    if role=="smith" and y>=13 and 3<=x<=12 and x not in (7,8): return hair
    if y>=14: return shade(skin,-12)
    return shade(skin,5 if speck(x,y,13)==4 else -7 if x in (1,14) else 0)

def resident_hat(role,p,face,x,y,w,h):
    transparent=(0,0,0,0)
    c=p["cloth"]; t=p["trim"]; a=p["accent"]; dark=p["dark"]
    if face=="bottom": return transparent
    if face=="top":
        if role=="guard": return SILVER if x not in (0,w-1) else t
        if role in ("archivist","astronomer","alchemist","trader"): return dark
        return transparent
    if face=="front":
        if role=="guard":
            if y<5: return SILVER if y<3 else t
            if y<13 and (x<3 or x>12): return dark if y>10 else SILVER
            if y==5 and 3<=x<=12: return dark
        elif role=="smith" and y in (2,3,4): return a if x in (7,8) else t
        elif role=="archivist" and y<3: return dark if y<2 else t
        elif role=="gardener" and y==3 and 2<=x<=13: return a if x%4==0 else c
        elif role=="astronomer":
            if y<4: return dark if y<3 else t
            if 6<=x<=9 and y in (4,5): return a
        elif role=="alchemist" and y<3: return c if y<2 else a
        elif role=="trader" and y<4: return dark if y<2 else t
        return transparent
    if role=="guard":
        if y<12: return SILVER if y<8 else dark
        return transparent
    if role in ("archivist","astronomer","alchemist","trader") and y<7:
        return dark if y<5 else t
    if role in ("smith","gardener") and y in (3,4): return t if role=="smith" else a
    return transparent

def resident_body(role,p,face,x,y,w,h):
    cloth,dark,trim,accent,apron=[p[k] for k in ("cloth","dark","trim","accent","apron")]
    if face in ("top","bottom"): return cloth if face=="top" else dark
    if y in (18,19,20): return trim if y==19 else dark
    if y>=22: return dark
    if face=="front":
        if y<3 and abs(x-7.5)<=4.5: return ICE if y==0 else trim
        if role in ("smith","gardener","alchemist"):
            if 3<=x<=12 and y>=5: 
                if y==6 and x in (4,11): return trim
                if role=="gardener" and 8<=y<=13 and (x==8 or x+y==17 or x-y==-3): return accent
                if role=="alchemist" and 11<=y<=14 and x in (5,6,9,10): return accent
                if y in (15,16) and 5<=x<=10: return shade(apron,-13)
                return shade(apron,6 if speck(x,y,12)==0 else 0)
            if (x,y) in ((3,2),(4,3),(5,4),(12,2),(11,3),(10,4)): return trim
        if role=="guard":
            if y<9: return (trim if x in (1,14) or y==7 else BLUE if 6<=x<=9 and 4<=y<=6 else ICE)
            if y in (9,10,14): return SILVER
            if x in (1,14): return trim
        if role=="archivist":
            if x in (2,13): return trim
            if 7<=y<=13 and 5<=x<=10:
                if x in (5,10) or y in (7,13): return trim
                if x in (7,8): return ICE
                return accent
        if role=="astronomer":
            if x in (2,13): return trim
            if (x,y) in ((4,7),(7,5),(11,8),(9,12),(5,15)): return accent
            if y==7 and 4<=x<=8: return SILVER
        if role=="trader":
            if abs(x-(2+y*.55))<1.6 and y<=18: return apron
            if 11<=x<=14 and 12<=y<=18: return shade(apron,-8 if y==17 else 0)
            if y==18 and 6<=x<=9: return trim
        if x in (0,15): return shade(cloth,-12)
    if face=="back":
        if role=="guard" and y<11: return trim if x in (1,w-2) or y==8 else ICE
        if role=="astronomer" and (abs(x-7.5)<1 or abs(y-10)<1) and 5<=x<=10 and 6<=y<=14: return accent
        if y==3 and x in range(2,w-2): return trim
        if role=="trader" and abs(x-(14-y*.5))<1.5: return apron
    return shade(cloth,6 if speck(x,y,11)==0 else -12 if face in ("west","east") else 0)

def resident_arm(role,p,face,x,y,w,h):
    if face=="bottom" or y>=20: return p["skin"] if role!="guard" else p["dark"]
    if role=="guard":
        if face=="top" or y<8: return p["trim"] if y in (1,6,7) else ICE
        if y in (14,15,19): return p["trim"]
        return SILVER if x not in (0,w-1) else p["dark"]
    if y in (2,3,17,18): return p["trim"]
    if role=="smith" and y>14: return p["apron"]
    if role=="gardener" and 8<y<14 and x==w//2: return p["accent"]
    return shade(p["cloth"],-8 if x in (0,w-1) else 6 if speck(x,y,3)==0 else 0)

def resident_leg(role,p,face,x,y,w,h):
    if face=="bottom" or y>=21: return DARK
    if y in (18,19): return p["trim"]
    if role=="guard" and y<18: return ICE if x in range(1,w-1) else SILVER
    return shade(p["dark"],11 if speck(x,y,9)<3 else 0)

def resident(role):
    p=ROLES[role]
    a=Atlas(64,32,2)
    a.box(0,0,8,8,8,lambda *args:resident_head(role,p,*args))
    a.box(32,0,8,8,8,lambda *args:resident_hat(role,p,*args),allow_alpha=True)
    a.box(16,16,8,12,4,lambda *args:resident_body(role,p,*args))
    a.box(40,16,4,12,4,lambda *args:resident_arm(role,p,*args))
    a.box(0,16,4,12,4,lambda *args:resident_leg(role,p,*args))
    return a.img

def coin():
    im=Image.new("RGBA",(16,16),(0,0,0,0))
    for y in range(16):
        for x in range(16):
            dx=x-7.5;dy=y-7.5;r=dx*dx+dy*dy
            if r>48: continue
            if r>36: c="#FFE3A0" if x+y<15 else "#89632E"
            elif r>26: c=OCHRE if x+y>15 else GOLD
            elif abs(dx)<1.5 and abs(dy)<1.5: c=TEAL
            elif (abs(dx)<1 and abs(dy)<=3.5) or (abs(dy)<1 and abs(dx)<=3.5): c=NAVY
            else: c=GOLD if (x+y)%7 else "#FFE3A0"
            im.putpixel((x,y),col(c))
    return im

def main():
    parser=ArgumentParser()
    parser.add_argument("--replace",action="store_true",help="Replace only this generator's named outputs")
    args=parser.parse_args()
    root=Path(__file__).resolve().parents[1]
    entity=root/"src/main/resources/assets/agartha/textures/entity"
    item=root/"src/main/resources/assets/agartha/textures/item"
    # All images are constructed and UV-validated before any output is written.
    outputs={entity/"polar_fox.png":polar_fox(),entity/"aurora_deer.png":aurora_deer(),entity/"cloud_whale.png":cloud_whale(),
             **{entity/(role+".png"):resident(role) for role in ROLES},item/"agarthan_coin.png":coin()}
    for path in outputs:
        if not path.parent.is_dir():
            raise SystemExit(f"Destination parent does not exist: {path.parent}")
        if path.exists() and not args.replace:
            raise SystemExit(f"Refusing to overwrite: {path}")
    for path,img in outputs.items():
        img.save(path,format="PNG")
        print(f"{path.name} {img.width}x{img.height}")

if __name__=="__main__":
    main()
