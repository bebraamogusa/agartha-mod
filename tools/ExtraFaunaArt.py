"""Original 0.9 extra fauna atlases, independent of the first visual candidate."""
from argparse import ArgumentParser
from pathlib import Path
from FaunaArt import (Atlas, ICE, FROST, SILVER, BLUE, TEAL, TURQUOISE, NAVY, NIGHT,
                       DUSK, GOLD, OCHRE, CREAM, DARK, animal_fur, shade, speck)

def owl_head(face,x,y,w,h):
    if face=="front":
        if y in (2,3,4) and (1<=x<=3 or 6<=x<=8):
            if y==3 and x in (2,7): return DARK
            return GOLD if y<=3 else OCHRE
        if y==1 and (1<=x<=3 or 6<=x<=8): return SILVER
        if y>=5 and x in (1,2,7,8): return CREAM
        return ICE
    return animal_fur(face,x,y,w,h,base=ICE,lower=CREAM,upper=FROST,mark=SILVER,n=6)

def owl_beak(face,x,y,w,h):
    return OCHRE if face=="bottom" or y>=h-1 else GOLD

def owl_body(face,x,y,w,h):
    if face=="front":
        if y>h//2 and (x+2*y)%5==0: return SILVER
        return CREAM if 1<x<w-2 else ICE
    return animal_fur(face,x,y,w,h,base=ICE,lower=CREAM,upper=FROST,mark=SILVER,n=2)

def owl_wing(face,x,y,w,h):
    if face=="top" or face=="bottom":
        if x>=w-2: return SILVER if face=="top" else FROST
        if y==h-1 and x%3!=0: return NIGHT
        if x in (w//2,w//2+1): return SILVER
        if (x+y)%8==0: return BLUE
        return FROST if face=="top" else ICE
    return SILVER if x>=w-1 else ICE

def owl_talon(face,x,y,w,h):
    return NIGHT if face=="bottom" else OCHRE

def polar_owl():
    a=Atlas(64,64)
    a.box(0,0,10,7,7,owl_head).box(36,0,2,2,2,owl_beak)
    a.box(0,16,8,9,6,owl_body).box(30,16,8,2,5,owl_wing)
    a.box(30,24,5,1,4,owl_wing).box(0,33,6,2,5,owl_wing)
    a.box(24,33,2,2,2,owl_talon)
    return a.img

def fly_body(face,x,y,w,h):
    if face=="front":
        if y==1 and x in (0,w-1): return GOLD
        if y>=2: return TURQUOISE
        return "#244354"
    if face=="bottom": return TEAL
    if y>=h-2 or x==w//2: return TEAL if (x+y)%3 else ICE
    return "#30566A" if (x+y)%2 else NIGHT

def fly_core(face,x,y,w,h):
    return ICE if (x+y)%3==0 else TEAL if y<h-1 else TURQUOISE

def fly_wing(face,x,y,w,h):
    if face=="top" or face=="bottom":
        return BLUE if x in (w//2,w-1) else ICE if (x+y)%5 else TEAL
    return BLUE

def fly_antenna(face,x,y,w,h):
    return GOLD if y==0 else NIGHT

def aurora_firefly():
    a=Atlas(32,32)
    a.box(0,0,4,4,5,fly_body).box(18,0,2,3,3,fly_core)
    a.box(0,10,5,1,3,fly_wing).box(18,10,1,2,1,fly_antenna)
    return a.img

def snow_puff(face,x,y,w,h):
    if face=="top": return ICE
    if face=="bottom": return SILVER
    if y<h//3: c=ICE
    elif y>=h-2: c=SILVER
    else: c=FROST
    return shade(c,4 if speck(x,y,5)==0 else -6 if speck(x,y,5)==5 else 0)

def snow_mask(face,x,y,w,h):
    if face=="front":
        if x in (0,w-1) or y==0: return SILVER
        if y in (1,2) and x in (1,w-2): return TEAL if y==1 else BLUE
        if y==3 and x in (2,3): return ICE
        return NAVY
    return SILVER if face=="bottom" else ICE

def snow_spirit():
    a=Atlas(64,64)
    a.box(0,0,8,8,8,snow_puff).box(34,0,2,5,5,snow_puff)
    a.box(48,0,4,3,4,snow_puff).box(0,18,6,4,1,snow_mask)
    a.box(16,18,4,3,4,lambda face,x,y,w,h:BLUE if x in (0,w-1) and y>=h-2 else snow_puff(face,x,y,w,h))
    return a.img

def main():
    parser=ArgumentParser()
    parser.add_argument("--replace",action="store_true",help="Replace only this generator's named outputs")
    args=parser.parse_args()
    root=Path(__file__).resolve().parents[1]
    entity=root/"src/main/resources/assets/agartha/textures/entity"
    outputs={entity/"polar_owl.png":polar_owl(),entity/"aurora_firefly.png":aurora_firefly(),entity/"snow_spirit.png":snow_spirit()}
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
