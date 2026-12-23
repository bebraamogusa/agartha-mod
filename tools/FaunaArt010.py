"""Agartha 0.10 original animal art, hand-shaped pixel clusters and real model UVs.
Run only against the matching 0.10 client geometry; no imported Minecraft images.
python tools/FaunaArt010.py --apply
"""
from argparse import ArgumentParser
from pathlib import Path
from PIL import Image,ImageDraw
from FaunaArt import Atlas,col,shade

# Cold ivory ranges are deliberately warm below and blue-gray above; no uniform neon bands.
ICE="#F5FAF4"; OCHRE="#B08A58"; WHITE="#F6F4E9"; FROST="#E0E9E8"; PEARL="#CEDFDF"; SILVER="#B0C5CC"; SHADE="#8DABB7"; DEEP="#647F91"
DARK="#34495B"; EYE="#152C3D"; GOLD="#E0AF61"; AMBER="#B78143"; MINT="#9DD9D2"; AQUA="#67B4B8"; TEAL="#488C98"
WARM="#E8DDCB"; SAND="#C9B9A5"; MOUTH="#4C5962"; BLUE="#8AC5D5"

class S:
    def __init__(self,w,h,bg):
        self.w=w;self.h=h;self.im=Image.new("RGBA",(w,h),col(bg));self.d=ImageDraw.Draw(self.im)
    def pt(self,x,y):return round(x*(self.w-1)),round(y*(self.h-1))
    def poly(self,pts,c):self.d.polygon([self.pt(*p) for p in pts],fill=col(c))
    def rect(self,x0,y0,x1,y1,c):self.d.rectangle([self.pt(x0,y0),self.pt(x1,y1)],fill=col(c))
    def line(self,pts,c,px=1):self.d.line([self.pt(*p) for p in pts],fill=col(c),width=px)
    def oval(self,x,y,rx,ry,c):
        self.d.ellipse([self.pt(x-rx,y-ry),self.pt(x+rx,y+ry)],fill=col(c))
    def dot(self,x,y,c):
        self.d.point(self.pt(x,y),fill=col(c))
    def fur(self,anchors,flow=1,delta=-15):
        # Each mark is one connected tapered fur cluster, not per-pixel noise.
        for i,(x,y) in enumerate(anchors):
            xx,yy=self.pt(x,y)
            if xx<1 or yy<1 or xx>=self.w-1 or yy>=self.h-1: continue
            base=self.im.getpixel((xx,yy))
            if base[3]!=255:continue
            k=delta if i%3!=1 else -delta//2
            c=shade(base,k);light=shade(base,max(5,-delta//2))
            length=3 if min(self.w,self.h)>=10 and i%3==0 else 2
            self.d.polygon([(xx,yy),(xx+flow,yy),(xx+flow*(length-1),yy+1),(xx+flow*length,yy+1),
                            (xx+flow,yy+2),(xx,yy+1)],fill=c)
            if i%4==0:self.d.point((xx,yy-1),fill=light)
    def mirror(self):return self.im.transpose(Image.Transpose.FLIP_LEFT_RIGHT)

def using(draw):
    cache={}
    def pixel(face,x,y,w,h):
        k=face,w,h
        if k not in cache:cache[k]=draw(face,w,h)
        return cache[k].getpixel((x,y))
    return pixel

def faceout(s,face):return s.mirror() if face=="west" else s.im
FUR_POINTS=[(.08,.27),(.17,.43),(.23,.17),(.29,.50),(.37,.32),(.43,.64),(.49,.22),(.56,.47),
            (.61,.72),(.68,.30),(.75,.52),(.82,.19),(.87,.64),(.91,.42),(.18,.76),(.35,.81)]

def fur_base(face,w,h,warm=False):
    low=WHITE if not warm else WARM
    s=S(w,h,PEARL)
    if face in ("west","east"):
        s.poly([(0,0),(1,0),(1,.29),(.88,.31),(.78,.22),(.65,.28),(.56,.22),(.44,.33),(.33,.24),(.22,.31),(.08,.28),(0,.35)],SILVER)
        s.poly([(0,.71),(.10,.59),(.17,.66),(.26,.55),(.39,.66),(.50,.59),(.64,.72),(.74,.58),(.86,.64),(1,.48),(1,1),(0,1)],low)
        s.poly([(0,.38),(.13,.25),(.23,.35),(.19,.48),(.30,.57),(.14,.55),(0,.66)],FROST)
        s.poly([(.67,.31),(.86,.28),(1,.39),(1,.52),(.89,.43),(.78,.51),(.77,.42)],PEARL)
    elif face=="top":
        s=S(w,h,SILVER)
        s.poly([(.25,0),(.72,0),(.64,.24),(.76,.39),(.63,.61),(.71,.81),(.62,1),(.34,1),(.39,.76),(.28,.62),(.37,.4),(.28,.23)],PEARL)
        s.poly([(.39,0),(.52,0),(.57,.34),(.47,.55),(.55,.79),(.47,1),(.38,.72),(.44,.39)],FROST)
    elif face=="bottom":
        s=S(w,h,low)
        s.poly([(0,0),(.17,.09),(.22,.24),(.12,.49),(.25,.68),(.18,1),(0,1)],PEARL)
        s.poly([(1,0),(.79,0),(.74,.31),(.86,.54),(.77,.82),(.85,1),(1,1)],PEARL)
    else:
        s=S(w,h,FROST)
        s.poly([(0,0),(1,0),(1,.32),(.82,.37),(.7,.19),(.54,.28),(.32,.23),(.22,.4),(0,.33)],PEARL)
        s.poly([(.13,.53),(.35,.48),(.53,.67),(.79,.48),(.92,.57),(.85,1),(.13,1)],low)
    s.fur(FUR_POINTS,delta=-13)
    return s

def small_eye(s,x,y,rx=.12,ry=.14,iris=GOLD):
    s.oval(x,y-.015,rx*1.35,ry*1.28,SHADE)
    s.oval(x,y,rx,ry,EYE)
    s.oval(x+.01,y,rx*.57,ry*.65,iris)
    s.oval(x+.035,y+.018,rx*.36,ry*.48,DARK)
    s.dot(x-.025,y-.04,WHITE)

def fox_head(face,w,h):
    s=fur_base(face,w,h)
    if face=="front":
        s.poly([(0,0),(1,0),(1,.20),(.79,.20),(.66,.09),(.53,.34),(.44,.33),(.32,.10),(.19,.21),(0,.22)],SILVER)
        s.poly([(0,.43),(.12,.31),(.28,.46),(.31,.59),(.20,.73),(.32,.89),(0,1)],WHITE)
        s.poly([(1,.43),(.88,.31),(.72,.46),(.69,.59),(.80,.73),(.68,.89),(1,1)],WHITE)
        small_eye(s,.24,.45,.12,.12);small_eye(s,.76,.45,.12,.12)
        s.line([(.12,.32),(.22,.29),(.33,.33)],DEEP)
        s.line([(.88,.32),(.78,.29),(.67,.33)],DEEP)
        s.poly([(.42,.54),(.58,.54),(.66,.89),(.5,1),(.34,.89)],WHITE)
    elif face in ("west","east"):
        s.poly([(0,.26),(.14,.18),(.31,.28),(.47,.2),(.55,.43),(.38,.65),(.44,.68),(.28,.72),(.24,.91),(0,1)],WHITE)
        small_eye(s,.25,.38,.115,.145)
        s.line([(.12,.25),(.22,.20),(.35,.25)],DEEP)
        s.line([(.06,.68),(.18,.72),(.32,.65)],SHADE)
        s.fur([(.44,.37),(.57,.42),(.61,.58),(.75,.31),(.82,.55)],delta=-12)
    return faceout(s,face)

def fox_muzzle(face,w,h):
    s=S(w,h,WHITE)
    s.poly([(0,0),(1,0),(1,.35),(.78,.43),(.2,.37),(0,.4)],PEARL)
    if face=="front":
        s.poly([(.17,.08),(.81,.08),(.92,.28),(.76,.60),(.52,.70),(.28,.59),(.08,.3)],DARK)
        s.line([(.32,.17),(.65,.17)],SHADE)
        s.line([(.50,.63),(.50,.82),(.26,.85)],MOUTH)
        s.line([(.50,.82),(.74,.85)],MOUTH)
    elif face in ("west","east"):
        s.poly([(0,0),(.19,.06),(.28,.35),(.10,.62),(0,.61)],DARK)
        s.line([(.05,.70),(.46,.79),(.9,.67)],MOUTH)
    return faceout(s,face)

def fox_ear(face,w,h):
    s=S(w,h,FROST)
    if face=="front":
        s.poly([(.18,.16),(.74,.1),(.92,.36),(.69,.85),(.36,.88),(.08,.39)],SHADE)
        s.poly([(.32,.20),(.61,.16),(.73,.38),(.52,.68),(.27,.53)],"#9B8791")
        s.line([(.08,.83),(.25,.94),(.78,.96)],WHITE)
    elif face=="back":s.poly([(0,0),(1,0),(1,.35),(.72,.29),(.56,.41),(.31,.30),(0,.4)],SILVER)
    return faceout(s,face)

def fox_leg(face,w,h):
    s=S(w,h,PEARL)
    s.poly([(0,.10),(.35,0),(.62,.27),(.54,.48),(.70,.68),(.21,.59),(0,.66)],FROST)
    s.poly([(0,.72),(.19,.62),(.42,.73),(.61,.67),(1,.77),(1,1),(0,1)],DARK)
    s.line([(0,.88),(.35,.85),(.7,.89),(1,.87)],DEEP)
    s.fur([(.15,.16),(.48,.35),(.50,.58)],delta=-10)
    return s.im

def fox_tail(kind,face,w,h):
    if face in ("west","east"):
        s=fur_base(face,w,h)
        # Actual tail points backwards. Mint tip sweeps diagonally into the ivory fur.
        start=.48 if kind=="base" else .05
        s.poly([(start,.04),(1,.01),(1,.96),(start+.2,.94),(start+.04,.80),(start+.14,.60),(start-.03,.46),(start+.09,.23)],MINT)
        s.poly([(start+.16,0),(1,0),(1,.34),(start+.34,.44),(start+.18,.29)],AQUA)
        s.poly([(start+.20,.70),(1,.59),(1,1),(start+.13,1)],"#C1E7DB")
        s.fur([(.25,.3),(.45,.7),(.62,.38),(.75,.54),(.87,.68)],delta=-11)
        return faceout(s,face)
    if face=="back":s=S(w,h,MINT);s.poly([(0,0),(1,0),(1,.28),(.35,.46),(0,.35)],AQUA);s.line([(0,.8),(.55,.92),(1,.7)],WHITE);return s.im
    if face in ("top","bottom"):
        s=S(w,h,MINT if kind=="tip" else FROST)
        s.poly([(0,0),(1,0),(1,.43),(.82,.49),(.6,.40),(.37,.56),(.22,.48),(0,.58)],AQUA if face=="top" else MINT)
        s.poly([(.28,.05),(.58,0),(.78,.22),(.68,.37),(.4,.42),(.21,.32)],MINT)
        s.fur([(.25,.12),(.67,.24),(.4,.39),(.28,.68),(.7,.82)],delta=-12)
        return s.im
    return fur_base(face,w,h).im

def polar_fox():
    a=Atlas(64,64,2)
    a.box(0,0,8,6,6,using(fox_head)).box(32,0,4,3,3,using(fox_muzzle)).box(48,0,3,4,2,using(fox_ear))
    a.box(0,16,7,6,11,using(lambda f,w,h:faceout(fur_base(f,w,h),f)))
    a.box(0,38,3,6,3,using(fox_leg)).box(14,38,4,4,9,using(lambda f,w,h:fox_tail("base",f,w,h)))
    a.box(44,38,3,3,4,using(lambda f,w,h:fox_tail("tip",f,w,h)))
    return a.img

def deer_body(face,w,h):
    s=fur_base(face,w,h,True)
    if face in ("west","east"):
        # Shoulder/rump contours follow the animal, not the rectangular UV shape.
        s.poly([(0,.22),(.14,.16),(.23,.23),(.28,.44),(.20,.53),(.14,.72),(.09,.64),(.13,.37),(0,.34)],SILVER)
        s.poly([(.69,.22),(.82,.11),(1,.19),(1,.39),(.89,.45),(.80,.62),(.76,.48),(.83,.27)],SILVER)
        s.poly([(0,.80),(.23,.67),(.45,.78),(.66,.70),(.81,.78),(1,.58),(1,1),(0,1)],WHITE)
        for x,y,r in [(.29,.28,.033),(.40,.39,.032),(.52,.28,.038),(.64,.36,.025),(.73,.48,.035),(.85,.33,.027)]:
            s.oval(x,y,r,.055,WHITE)
            s.dot(x,y-.02,FROST)
        s.fur([(.09,.42),(.17,.53),(.29,.69),(.38,.25),(.55,.49),(.63,.58),(.79,.27),(.84,.5)],delta=-13)
    return faceout(s,face)

def deer_neck(face,w,h):
    s=fur_base(face,w,h,True)
    if face in ("west","east"):
        s.poly([(0,0),(.31,.12),(.43,.30),(.30,.56),(.42,.77),(.17,1),(0,1)],WHITE)
        s.poly([(.74,0),(1,0),(1,1),(.72,.88),(.82,.74),(.63,.50),(.83,.30)],SILVER)
        s.fur([(.32,.22),(.42,.45),(.26,.7),(.73,.22),(.66,.62)],delta=-15)
    return faceout(s,face)

def deer_head(face,w,h):
    s=fur_base(face,w,h,True)
    if face in ("west","east"):
        s.poly([(0,.23),(.22,.11),(.34,.24),(.45,.37),(.36,.74),(.2,.87),(0,.74)],WHITE)
        s.poly([(.36,.10),(.65,.07),(.81,.27),(.69,.43),(.54,.35)],SILVER)
        small_eye(s,.32,.38,.14,.18,iris="#B68A55")
        s.line([(.16,.22),(.30,.18),(.42,.24)],DEEP)
        s.line([(.05,.77),(.23,.78),(.36,.74)],SAND)
    elif face=="front":
        s.poly([(.32,.02),(.68,.02),(.62,.27),(.72,.47),(.61,.76),(.59,1),(.41,1),(.39,.76),(.28,.47),(.38,.27)],WHITE)
        small_eye(s,.16,.43,.115,.12,iris="#B68A55");small_eye(s,.84,.43,.115,.12,iris="#B68A55")
        s.line([(.30,.63),(.52,.68),(.69,.61)],SAND)
    return faceout(s,face)

def deer_muzzle(face,w,h):
    s=S(w,h,WHITE)
    s.poly([(0,0),(1,0),(1,.42),(.74,.50),(.22,.40),(0,.46)],SAND)
    if face=="front":
        s.poly([(.13,.04),(.89,.04),(.95,.29),(.70,.43),(.52,.36),(.30,.43),(.05,.3)],DARK)
        s.dot(.27,.17,EYE);s.dot(.74,.17,EYE)
        s.line([(.5,.38),(.50,.70),(.22,.75)],MOUTH)
        s.line([(.50,.70),(.78,.75)],MOUTH)
    elif face in ("west","east"):
        s.poly([(0,0),(.23,0),(.36,.30),(.18,.43),(0,.36)],DARK)
        s.line([(.06,.65),(.48,.75),(.93,.65)],MOUTH)
    return faceout(s,face)

def deer_ear(face,w,h):
    s=S(w,h,FROST)
    if face in ("front","west","east"):
        s.poly([(.12,.16),(.64,.10),(.88,.21),(.73,.69),(.48,.87),(.21,.57)],SAND)
        s.poly([(.36,.19),(.67,.24),(.57,.62),(.36,.56)],"#8C929C")
    s.line([(.12,.05),(.25,.20),(.18,.55)],WHITE)
    return faceout(s,face)

def deer_leg(face,w,h):
    s=S(w,h,PEARL)
    s.poly([(0,0),(.55,.01),(.65,.24),(.42,.4),(.62,.64),(.18,.72),(0,.56)],WHITE)
    s.poly([(0,.62),(.20,.53),(.44,.66),(.70,.58),(1,.69),(1,.83),(0,.83)],SILVER)
    s.rect(0,.84,1,1,DARK)
    s.line([(0,.84),(.5,.82),(1,.85)],SAND)
    s.line([(.5,.89),(.5,1)],EYE)
    s.fur([(.23,.15),(.47,.31),(.40,.44),(.21,.61)],delta=-10)
    return s.im

def antler(face,w,h):
    s=S(w,h,TEAL)
    if face=="top":return S(w,h,WHITE).im
    if face=="bottom":return S(w,h,DEEP).im
    s.poly([(0,0),(1,0),(1,.35),(.68,.46),(.28,.29),(0,.41)],BLUE)
    s.poly([(0,0),(1,0),(.81,.19),(.32,.24),(0,.11)],WHITE)
    s.poly([(0,.40),(.32,.35),(.29,.67),(.56,.79),(.35,1),(0,1)],DEEP)
    s.line([(.65,.16),(.65,.42),(.83,.57),(.74,.85)],MINT)
    return s.im

def aurora_deer():
    a=Atlas(128,64,2)
    a.box(0,0,10,10,18,using(deer_body)).box(62,0,5,10,6,using(deer_neck))
    a.box(90,0,7,6,9,using(deer_head)).box(90,16,5,3,4,using(deer_muzzle)).box(110,16,2,5,4,using(deer_ear))
    a.box(0,30,3,14,3,using(deer_leg)).box(18,30,2,8,2,using(antler)).box(28,30,1,5,1,using(antler))
    a.box(34,30,2,4,2,using(antler)).box(44,30,4,4,4,using(lambda f,w,h:faceout(fur_base(f,w,h,True),f)))
    return a.img

# Whale uses 4x logical texture resolution because its renderer is scaled 4x.
WWHITE="#F2F7FC"; WPEARL="#E1EDF5"; WBLUE="#CADFEA"; WSILVER="#A8C6D9"; WAZURE="#7FA8C1"; WTEAL="#70AEBB"; WSHADOW="#94B2C7"; WDEEP="#4A718D"

def constellation(s,points):
    if len(points)>1: s.line(points,"#A6C8D6",max(1,s.h//24))
    for k,(x,y) in enumerate(points):
        radius=2 if k%3 else 3
        xx,yy=s.pt(x,y)
        s.d.ellipse((xx-radius,yy-radius,xx+radius,yy+radius),fill=col("#AFD4DE"))
        s.d.line((xx-radius-1,yy,xx+radius+1,yy),fill=col(WWHITE),width=1)
        s.d.line((xx,yy-radius-1,xx,yy+radius+1),fill=col(WWHITE),width=1)
        s.d.point((xx,yy),fill=col("#FFFFFF"))

def whale_skin(kind,face,w,h):
    s=S(w,h,WPEARL)
    if face in ("west","east"):
        s.poly([(0,0),(1,0),(1,.45),(.9,.36),(.77,.31),(.66,.41),(.55,.43),(.38,.29),(.25,.26),(.15,.38),(0,.43)],WSILVER)
        s.poly([(0,0),(1,0),(1,.16),(.86,.12),(.72,.23),(.61,.17),(.48,.21),(.32,.10),(.14,.18),(0,.24)],WBLUE)
        s.poly([(0,.50),(.12,.41),(.20,.36),(.34,.50),(.48,.61),(.63,.48),(.79,.43),(.91,.52),(1,.60),(1,.70),(.89,.61),(.78,.52),(.63,.55),(.50,.70),(.36,.59),(.20,.45),(.1,.51),(0,.59)],WAZURE)
        s.poly([(0,.63),(.16,.60),(.30,.70),(.45,.82),(.58,.77),(.72,.64),(.86,.70),(1,.82),(1,1),(0,1)],WWHITE)
        if kind=="body":
            constellation(s,[(.17,.41),(.25,.49),(.31,.60),(.36,.51)])
            constellation(s,[(.65,.45),(.71,.38),(.76,.44)])
            s.dot(.86,.29,WWHITE);s.dot(.48,.18,WWHITE)
        if kind=="nose":
            s.oval(.28,.47,.105,.17,WSHADOW)
            s.oval(.28,.47,.072,.118,EYE)
            s.oval(.27,.46,.032,.06,WTEAL)
            s.dot(.25,.41,WWHITE)
            s.line([(.04,.75),(.20,.78),(.36,.83),(.60,.78),(.84,.67)],WDEEP,max(1,h//22))
            s.line([(.05,.80),(.21,.82),(.36,.86),(.57,.82)],WWHITE,1)
        if kind=="snout":s.line([(.03,.65),(.22,.75),(.53,.80),(.91,.66)],WDEEP,max(1,h//22))
        if kind in ("top","belly","headtop","headbelly"):
            # Narrow side strips blend into shell colors, not a contrasting hard stripe.
            tint=WBLUE if "top" in kind else WPEARL
            s=S(w,h,tint)
            s.poly([(0,0),(1,0),(1,.43),(.76,.52),(.52,.34),(.27,.39),(0,.57)],WSILVER if "top" in kind else WBLUE)
    elif face=="top":
        s=S(w,h,WBLUE)
        s.poly([(0,0),(.25,.06),(.35,.21),(.22,.41),(.33,.56),(.26,.71),(.35,1),(0,1)],WSILVER)
        s.poly([(1,0),(.76,0),(.64,.29),(.78,.49),(.67,.68),(.75,.89),(.66,1),(1,1)],WSILVER)
        s.poly([(.36,0),(.58,0),(.69,.26),(.50,.42),(.63,.63),(.55,.84),(.64,1),(.43,1),(.33,.74),(.46,.51),(.36,.24)],WPEARL)
        if kind in ("body","top"):constellation(s,[(.47,.16),(.56,.25),(.51,.43),(.60,.48)])
    elif face=="bottom":
        s=S(w,h,WWHITE)
        s.poly([(0,0),(.20,.12),(.17,.34),(.28,.52),(.20,.83),(.22,1),(0,1)],WBLUE)
        s.poly([(1,0),(.78,.09),(.82,.37),(.72,.57),(.81,.84),(.77,1),(1,1)],WBLUE)
        if kind in ("body","belly","nose","headbelly"):
            # Ventral pleats taper inward on the front and rear; organic, not ladder stripes.
            for x in (.23,.35,.47,.53,.65,.77):
                s.line([(.5+(x-.5)*.54,.06),(.5+(x-.5)*.92,.21),(x,.48),(.5+(x-.5)*.88,.75),(.5+(x-.5)*.42,.90)],WSILVER,max(1,w//60))
            if kind in ("body","belly"):
                constellation(s,[(.34,.66),(.40,.72),(.55,.69)])
    else:
        s.poly([(0,0),(1,0),(1,.30),(.78,.33),(.67,.25),(.32,.25),(.16,.34),(0,.28)],WBLUE)
        s.poly([(0,.68),(.18,.77),(.34,.61),(.68,.61),(.80,.74),(1,.68),(1,1),(0,1)],WWHITE)
        if kind in ("nose","snout") and face=="front":
            s.line([(.06,.63),(.23,.72),(.52,.78),(.78,.72),(.94,.63)],WDEEP,max(1,h//25))
    return faceout(s,face)

def whale_fin(face,w,h):
    s=S(w,h,WBLUE)
    if face in ("top","bottom"):
        s.poly([(0,0),(1,0),(1,.21),(.72,.28),(.45,.20),(.25,.33),(0,.27)],WSILVER)
        s.poly([(0,.72),(.32,.62),(.56,.73),(.74,.57),(1,.58),(1,1),(0,1)],WPEARL)
        s.poly([(0,.32),(.32,.43),(.65,.35),(1,.42),(1,.56),(.61,.47),(.33,.54),(0,.42)],WAZURE)
        s.line([(.18,.63),(.39,.69),(.67,.64),(.82,.57)],WTEAL,max(1,h//22))
    else:
        s.poly([(0,0),(1,0),(1,.28),(0,.42)],WSILVER)
        s.line([(0,.72),(.4,.65),(.8,.82),(1,.7)],WPEARL)
    return s.im

def cloud_whale():
    a=Atlas(256,128,4)
    for u,v,w,h,d,kind in [(0,0,22,10,40,"body"),(0,72,18,3,36,"top"),(116,72,18,3,36,"belly"),
                          (128,0,20,10,12,"nose"),(132,56,16,3,11,"headtop"),(188,56,14,2,11,"headbelly"),
                          (192,0,14,8,6,"snout"),(0,114,18,9,4,"tail"),(128,25,14,8,10,"tail"),(178,25,8,6,12,"tail")]:
        a.box(u,v,w,h,d,using(lambda f,w,h,k=kind:whale_skin(k,f,w,h)))
    a.box(236,0,3,3,7,using(whale_fin)).box(0,56,10,2,7,using(whale_fin)).box(46,114,6,1,5,using(whale_fin))
    a.box(48,56,10,2,12,using(whale_fin)).box(102,56,6,1,8,using(whale_fin))
    return a.img

def owl_feathers(face,w,h):
    s=S(w,h,FROST if face=="top" else WHITE)
    if face in ("west","east","back","front"):
        s.poly([(0,0),(1,0),(1,.22),(.82,.27),(.75,.16),(.60,.26),(.49,.15),(.31,.24),(.15,.14),(0,.23)],SILVER)
        for i,(x,y) in enumerate([(.13,.24),(.34,.19),(.56,.28),(.81,.21),(.20,.49),(.44,.40),(.68,.50),(.87,.45),(.10,.72),(.37,.67),(.58,.78),(.78,.69)]):
            s.poly([(x-.055,y-.03),(x+.055,y-.03),(x+.07,y+.09),(x,y+.14),(x-.06,y+.06)],PEARL if i%3 else SHADE)
        s.poly([(0,.80),(.15,.73),(.22,.88),(.38,.70),(.54,.81),(.66,.72),(.83,.86),(1,.72),(1,1),(0,1)],WHITE)
    else:
        s.fur(FUR_POINTS,delta=-14)
    return faceout(s,face)

def owl_face(face,w,h):
    s=S(w,h,PEARL)
    if face=="front":
        # Facial disk: stepped concentric mask, amber eye rings with dark horizontal pupils.
        s.poly([(0,.27),(.15,.08),(.43,.02),(.50,.11),(.57,.02),(.85,.08),(1,.27),(1,.68),(.85,.90),(.52,1),(.15,.90),(0,.68)],SHADE)
        s.poly([(.05,.3),(.23,.12),(.44,.12),(.50,.23),(.56,.12),(.77,.12),(.95,.30),(.91,.70),(.76,.86),(.50,.94),(.24,.86),(.09,.70)],WHITE)
        for x in (.28,.72):
            s.oval(x,.43,.16,.22,SILVER)
            s.oval(x,.43,.124,.173,GOLD)
            s.oval(x,.44,.082,.122,EYE)
            s.dot(x-.025,.36,WHITE)
        s.poly([(.45,.64),(.55,.64),(.58,.77),(.50,.86),(.42,.77)],SAND)
        s.line([(.1,.66),(.22,.74),(.34,.71)],PEARL);s.line([(.9,.66),(.78,.74),(.66,.71)],PEARL)
    return s.im

def owl_beak(face,w,h):
    s=S(w,h,AMBER)
    s.poly([(0,0),(1,0),(1,.37),(.8,.53),(.52,.60),(.20,.46),(0,.4)],GOLD)
    s.line([(.15,.77),(.5,.92),(.84,.77)],DARK)
    return s.im

def owl_wing(face,w,h):
    s=S(w,h,FROST)
    if face in ("top","bottom"):
        for i in range(4):
            y=(i+.5)/4
            c=WHITE if (i%2 or face=="bottom") else PEARL
            s.poly([(0,max(0,y-.11)),(.36,max(0,y-.13)),(.72,max(0,y-.12)),(1,y-.06),(1,y+.055),(.68,y+.11),(.30,y+.06),(0,y+.12)],c)
            s.poly([(.53,y-.07),(.72,y-.08),(.82,y-.03),(.99,y-.04),(.99,y+.04),(.82,y+.08),(.64,y+.035)],SILVER)
            s.line([(.14,y),(.39,y+.035),(.69,y+.025),(.93,y)],SHADE,1)
        s.poly([(0,0),(.18,.05),(.26,.19),(.18,.75),(0,1)],PEARL)
    else:
        s.poly([(0,0),(1,0),(1,.35),(.66,.47),(.37,.28),(0,.44)],SILVER)
        s.line([(.08,.77),(.32,.66),(.61,.82),(.91,.72)],WHITE)
    return s.im

def owl_talon(face,w,h):
    s=S(w,h,OCHRE);s.line([(0,.12),(.8,.1)],GOLD);s.line([(.15,.82),(.8,.82)],DARK);return s.im

def polar_owl():
    a=Atlas(64,64,2)
    a.box(0,0,8,7,7,using(owl_feathers)).box(32,0,10,5,5,using(owl_feathers))
    a.box(10,46,8,6,1,using(owl_face)).box(0,46,2,2,2,using(owl_beak))
    a.box(0,16,8,9,6,using(owl_feathers)).box(30,16,8,2,5,using(owl_wing))
    a.box(30,24,5,1,4,using(owl_wing)).box(0,33,6,2,5,using(owl_wing)).box(24,33,2,2,2,using(owl_talon))
    return a.img

def fly_head(face,w,h):
    s=S(w,h,"#36696E")
    s.poly([(0,0),(1,0),(1,.48),(.63,.35),(.28,.44),(0,.35)],DARK)
    if face in ("front","east","west"):
        if face=="front":
            s.oval(.18,.37,.22,.23,EYE);s.oval(.82,.37,.22,.23,EYE)
            s.dot(.16,.30,GOLD);s.dot(.84,.30,GOLD)
        else:
            s.oval(.22,.40,.19,.28,EYE);s.dot(.18,.31,GOLD)
    s.poly([(0,.77),(.42,.60),(.60,.61),(1,.79),(1,1),(0,1)],MINT)
    return faceout(s,face)

def fly_abdomen(face,w,h):
    s=S(w,h,"#4D9398")
    s.poly([(0,0),(1,0),(1,.29),(.73,.43),(.42,.19),(.18,.40),(0,.27)],TEAL)
    s.poly([(.12,.32),(.42,.15),(.67,.26),(.84,.61),(.58,.86),(.30,.75)],MINT)
    s.poly([(.31,.33),(.54,.27),(.68,.48),(.54,.61),(.36,.64)],"#CBE9D9")
    s.line([(.09,.84),(.29,.94),(.71,.94),(.94,.82)],"#397B86")
    return s.im

def fly_wing(face,w,h):
    transparent=(0,0,0,0)
    s=S(w,h,transparent)
    if face in ("top","bottom"):
        s.poly([(0,.18),(.26,.08),(.66,.0),(.90,.20),(1,.57),(.81,.83),(.32,1),(0,.75)],("#B9D7DC"+"B4"))
        s.poly([(.08,.30),(.35,.22),(.69,.16),(.83,.32),(.59,.57),(.12,.63)],"#E9F7EEBF")
        s.line([(.05,.42),(.43,.36),(.77,.30)],"#78AAB4E6")
        s.line([(.43,.36),(.62,.78)],"#89B8C2D0")
    else:
        s.poly([(0,0),(1,0),(1,1),(0,1)],"#91BFC8C8")
    return s.im

def fly_antenna(face,w,h):
    s=S(w,h,DARK);s.dot(.55,0,"#B38D5E");return s.im

def aurora_firefly():
    a=Atlas(32,32,2)
    a.box(0,0,3,3,4,using(fly_head)).box(16,0,4,3,4,using(fly_abdomen))
    a.box(18,10,1,1,1,using(fly_antenna))
    a.box(0,10,4,1,3,using(fly_wing),allow_alpha=True)
    a.box(0,15,2,1,2,using(fly_wing),allow_alpha=True)
    return a.img

def snow_puff(face,w,h):
    s=S(w,h,FROST)
    if face=="top":
        s.poly([(0,.19),(.23,0),(.50,.05),(.71,0),(1,.18),(1,.52),(.78,.74),(.44,.65),(.23,.88),(0,.64)],WHITE)
        s.poly([(.53,.46),(.78,.39),(.93,.63),(.75,.82),(.51,.72)],PEARL)
    else:
        s.poly([(0,.09),(.23,0),(.35,.11),(.61,.02),(.84,.16),(1,.07),(1,.38),(.83,.32),(.68,.46),(.53,.32),(.32,.44),(.18,.25),(0,.38)],WHITE)
        s.poly([(0,.59),(.17,.47),(.29,.64),(.49,.52),(.64,.70),(.82,.57),(1,.68),(1,1),(0,1)],PEARL)
        s.poly([(0,.82),(.21,.70),(.35,.88),(.58,.79),(.76,.93),(1,.76),(1,1),(0,1)],SILVER)
        s.poly([(.1,.41),(.23,.28),(.38,.38),(.29,.52),(.12,.57)],WHITE)
        s.poly([(.64,.39),(.77,.27),(.91,.4),(.86,.57),(.72,.52)],WHITE)
    return s.im

def snow_face(face,w,h):
    s=S(w,h,FROST)
    if face=="front":
        # Frosted mask blends into pale fur. No dark rectangular screen.
        s.poly([(0,.30),(.15,.08),(.44,.05),(.65,.1),(.83,.16),(1,.32),(.95,.76),(.75,.91),(.30,1),(.05,.78)],PEARL)
        s.poly([(.02,.36),(.19,.16),(.42,.19),(.51,.28),(.65,.17),(.83,.20),(.95,.4),(.82,.71),(.63,.83),(.31,.90),(.12,.72)],ICE)
        for x in (.26,.74):
            s.oval(x,.45,.17,.22,SHADE)
            s.oval(x,.46,.12,.17,EYE)
            s.dot(x-.035,.4,TEAL)
            s.dot(x+.02,.38,WHITE)
        s.line([(.42,.69),(.50,.76),(.60,.69)],DEEP)
        s.dot(.5,.14,MINT)
    return s.im

def snow_spirit():
    a=Atlas(64,64,2)
    a.box(0,0,7,7,7,using(snow_puff)).box(34,0,2,4,4,using(snow_puff))
    a.box(48,0,3,3,3,using(snow_puff)).box(0,18,5,4,1,using(snow_face))
    a.box(16,18,4,3,4,using(snow_puff))
    return a.img

def make_images():
    return {"polar_fox":polar_fox(),"aurora_deer":aurora_deer(),"cloud_whale":cloud_whale(),"polar_owl":polar_owl(),
            "aurora_firefly":aurora_firefly(),"snow_spirit":snow_spirit()}

def main():
    parser=ArgumentParser()
    parser.add_argument("--apply",action="store_true",help="Replace only the six named fauna PNGs")
    args=parser.parse_args()
    outputs=make_images()
    if not args.apply:
        for name,img in outputs.items():print(name,img.size,img.mode)
        return
    root=Path(__file__).resolve().parents[1]
    entity=root/"src/main/resources/assets/agartha/textures/entity"
    for name in outputs:
        path=entity/(name+".png")
        if not path.is_file():raise SystemExit(f"Expected existing fauna file missing: {path}")
    for name,img in outputs.items():img.save(entity/(name+".png"),format="PNG")

if __name__=="__main__":
    main()
