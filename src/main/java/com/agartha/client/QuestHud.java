package com.agartha.client;

import com.agartha.teleport.AgarthaTeleport;
import com.agartha.worldgen.QuestState;
import com.agartha.worldgen.JourneyHint;
import net.minecraft.util.Mth;
import com.agartha.worldgen.Resident;
import java.util.*;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class QuestHud {
    static final KeyMapping KEY=new KeyMapping("key.agartha.journal",74,KeyMapping.Category.MISC);
    private static QuestState state;
    private static int mode,completedAt,chosen=-1,forBits=-1;
    private static int selected(Minecraft mc){
        if(state==null||mc.player==null)return 11;
        if(chosen<0||forBits!=state.bits()){forBits=state.bits();chosen=QuestState.localStep(forBits,mc.player.blockPosition());}
        return chosen;
    }
    private static BlockPos target,navigationTarget;
    private static JourneyHint journey;
    private static List<BlockPos> route=List.of();
    private static final int[] FIRST={0,1,3,4,8,11};
    private static BlockPos lastStart,lastVia;
    private static int planned;
    private static HudLayout layout;
    static void reset(){chosen=-1;forBits=-1;lastStart=null;state=null;target=null;navigationTarget=null;route=List.of();completedAt=0;layout=null;brief=null;journey=null;}
    static void updateJourney(JourneyHint next){journey=next;if(next.open())mode=1;}
    static void update(QuestState next) {
        if(state==null || next.bits()!=state.bits()) {
            target=null;
            navigationTarget=null;
            lastStart=null;
            route=List.of();
            var p=Minecraft.getInstance().player;
            if(next.bits()==QuestState.COMPLETE && p!=null) completedAt=p.tickCount;
        }
        if(next.open()) mode=1;
        state=next;
    }
    private static Component tr(String id,Object... args){return Component.translatable("trail.agartha."+id,args);}
    // The font splitter performs locale-aware wrapping/reordering; cache only display data.
    // LanguageManager injects a new Language on reload; changing font or GUI width also invalidates.
    private static final class HudLayout {
        final Font font;
        final Language language;
        final int width,step,bits,countWidth,chapter;
        final List<FormattedCharSequence> lines;
        final FormattedCharSequence count;
        final FormattedCharSequence[] titles=new FormattedCharSequence[5],summaries=new FormattedCharSequence[5];
        final boolean[] done=new boolean[5];
        private InputConstants.Key keyCode;
        private KeyModifier keyModifier;
        private FormattedCharSequence keyText;
        private int keyWidth;
        private int distance=Integer.MIN_VALUE;
        private Component distanceText;

        HudLayout(Font font,Language language,int width,int step,int bits){
            this.font=font;this.language=language;this.width=width;this.step=step;this.bits=bits;
            int c=0;
            while(c<4 && step>=FIRST[c+1])c++;
            chapter=c;
            lines=font.split(tr("step"+step),width-18);
            // City objectives are a separate counter from the compact 13-chapter journey.
            int completed=Integer.bitCount(bits);
            int available=width-24-font.width(tr("title"+chapter));
            Component raw=tr("city_task_count",completed);
            if(font.width(raw)>available)raw=tr("task_count",completed);
            if(font.width(raw)>available)raw=Component.literal(completed+"/11");
            countWidth=font.width(raw);
            count=raw.getVisualOrderText();
            for(int j=0;j<5;j++){
                titles[j]=tr("title"+j).getVisualOrderText();
                int known=0,total=FIRST[j+1]-FIRST[j];
                for(int i=FIRST[j];i<FIRST[j+1];i++)known+=(bits>>i)&1;
                done[j]=known==total;
                summaries[j]=language.getVisualOrder(FormattedText.of(known+"/"+total));
            }
        }
        boolean matches(Font f,Language l,int w,int n,int b){
            return font==f && language==l && width==w && step==n && bits==b;
        }
        Component distanceText(int value){
            if(distanceText==null || value!=distance){
                distance=value;distanceText=tr("distance",value);
            }
            return distanceText;
        }
        void updateKey(){
            var code=KEY.getKey();
            var modifier=KEY.getKeyModifier();
            if(keyText!=null && code.equals(keyCode) && modifier==keyModifier)return;
            keyCode=code;keyModifier=modifier;
            String key=KEY.getTranslatedKeyMessage().getString()+" • "+tr("journal").getString();
            keyWidth=font.width(key);
            keyText=language.getVisualOrder(FormattedText.of(key));
        }
    }
    private static boolean active(Minecraft mc) {
        return mc.player!=null&&mc.player.isAlive()&&mc.level!=null&&JourneyHint.Layer.of(mc.level.dimension())!=JourneyHint.Layer.NONE;
    }
    static void tick(Minecraft mc) {
        if(!active(mc)){reset();return;}
        while(KEY.consumeClick()) {mode=(mode+1)%3;target=null;navigationTarget=null;lastStart=null;route=List.of();}
        if(!mc.level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)){target=null;navigationTarget=null;lastStart=null;route=List.of();return;}
        if(state==null || mode==2 || mc.screen!=null || mc.options.hideGui) return;
        int n=selected(mc);
        var p=mc.player;
        if(n>=11) return;
        if(target==null || p.tickCount%16==0) {
            target=QuestState.TARGETS[n];
            if(n==0 || n==3) {
                var closest=mc.level.getEntitiesOfClass(Resident.class,p.getBoundingBox().inflate(40)).stream()
                    // Chapter I must point to a merchant with stock accessible at rank zero.
                    // New professions require reputation and the guard never trades.
                    .filter(r->r.isAlive() && (n==0 ?
                        r.getType()==Resident.GUIDE.get() || r.getType()==Resident.HEALER.get() || r.getType()==Resident.SEER.get()
                        : r.getType()==Resident.HEALER.get()))
                    .min(Comparator.comparingDouble(r->r.distanceToSqr(p)));
                if(closest.isPresent()) target=closest.get().blockPosition();
            }
            if(n==6 && mc.level.hasChunk(0,6)) {
                var door=mc.level.getBlockState(new BlockPos(9,89,101));
                if(door.is(Blocks.IRON_DOOR) && !door.getValue(BlockStateProperties.OPEN))
                    target=new BlockPos(4,89,106);
            }
            var start=p.blockPosition();
            BlockPos via=target;
            // Do not lead a northbound visitor straight into the observatory walls.
            if(start.getZ()>110 && target.getZ()<74 && Math.abs(start.getX())<19)
                via=new BlockPos(target.getX()<0?-21:21,89,116);
            else if(start.getZ()>75 && target.getZ()<74 && Math.abs(start.getX())>=19)
                via=new BlockPos(start.getX()<0?-21:21,89,72);
            else if(start.getZ()<75 && target.getZ()>114 && Math.abs(start.getX())<19)
                via=new BlockPos(start.getX()<0?-21:21,89,72);
            else if(start.getZ()<113 && target.getZ()>114 && Math.abs(start.getX())>=19)
                via=new BlockPos(start.getX()<0?-21:21,89,116);
            navigationTarget=via;
            if(mc.options.particles().get()==net.minecraft.server.level.ParticleStatus.MINIMAL){
                lastStart=null;
                route=List.of();
            }else if(!start.equals(lastStart)||!via.equals(lastVia)||p.tickCount<planned||p.tickCount-planned>=32){
                route=Trail.path(mc.level,start,via);
                lastStart=start;lastVia=via;planned=p.tickCount;
            }
        }
        if(p.tickCount%4!=0 || p.distanceToSqr(target.getCenter())<6.25) return;
        var particles=mc.options.particles().get();
        if(particles==net.minecraft.server.level.ParticleStatus.MINIMAL)return;
        int stride=particles==net.minecraft.server.level.ParticleStatus.DECREASED?3:1;
        for(int i=0;i<Math.min(18,route.size());i+=stride) {
            var b=route.get(i);
            boolean spark=(p.tickCount/4-i)%5==0;
            mc.level.addParticle(spark ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON,
                b.getX()+.5,b.getY()+.26,b.getZ()+.5,0,.006,0);
        }
        if(target.distSqr(p.blockPosition())<100 && p.tickCount%8==0)
            mc.level.addParticle(ParticleTypes.END_ROD,target.getX()+.5,target.getY()+(n==0 || n==3 ? 2.4 : 1.35),target.getZ()+.5,0,.025,0);
    }
    private static void drawCityJournal(GuiGraphicsExtractor g,Minecraft mc) {
        int n=selected(mc);
        int w=Math.min(205,g.guiWidth()-22),x=9,y=16;
        var font=mc.font;
        var language=Language.getInstance();
        if(layout==null || !layout.matches(font,language,w,n,state.bits()))
            layout=new HudLayout(font,language,w,n,state.bits());
        var display=layout;
        display.updateKey();
        var lines=display.lines;
        int height=39+lines.size()*10+(mode==1?61:0);
        int extra=(mode==1&&g.guiHeight()>height+y+29)?24:0;
        height+=extra;
        g.fill(x,y,x+w,y+height,0xc111192b);
        g.fill(x,y,x+2,y+height,0xffedc475);
        g.text(font,display.titles[display.chapter],x+8,y+6,0xffffda8b);
        g.text(font,display.count,x+w-display.countWidth-7,y+6,0xfff8eaca);
        int row=y+19;
        for(var line:lines){g.text(font,line,x+8,row,0xfff0f5ff);row+=10;}
        for(int j=0;j<11;j++) {
            int dx=(w-14)/11;
            g.fill(x+8+j*dx,row+1,x+7+(j+1)*dx,row+3,
                (state.bits()&(1<<j))!=0 ? 0xff77e4c4 : j==n ? 0xffffce72 : 0xff566079);
        }
        if(n<11 && target!=null) {
            int dist=(int)Math.sqrt(target.distSqr(mc.player.blockPosition()));
            g.text(font,display.distanceText(dist),x+8,row+8,0xffa7e5ff);
        }
        g.text(font,display.keyText,x+w-7-display.keyWidth,row+8,0xffd0d7e5);
        if(mode==1) {
            for(int j=0;j<5;j++) {
                int yy=row+22+j*11;
                g.text(font,display.titles[j],x+8,yy,display.done[j]?0xff77e4c4:0xffe6daac);
                g.text(font,display.summaries[j],x+w-30,yy,0xffe6daac);
            }
        }
        if(extra!=0){
            g.text(font,jtr("return_cmd"),x+8,y+height-21,0xffd0d7e5);
            g.text(font,jtr("commands_hint"),x+8,y+height-10,0xffd0d7e5);
        }
    }

    private static Component jtr(String key,Object...args){return Component.translatable("journey.agartha."+key,args);}
    private static JourneyHint validJourney(Minecraft mc){
        return journey!=null&&mc.level!=null&&journey.layer()==JourneyHint.Layer.of(mc.level.dimension())
            &&journey.goal()!=JourneyHint.Goal.NONE?journey:null;
    }
    private static BlockPos bearingTarget(Minecraft mc){
        if(!route.isEmpty()){
            // A loaded route's near waypoint is more useful than an arrow into the observatory wall.
            for(int i=Math.min(5,route.size()-1);i<route.size();i++){
                BlockPos point=route.get(i);
                if(mc.player.distanceToSqr(point.getCenter())>1.8)return point;
            }
        }
        return navigationTarget!=null?navigationTarget:target;
    }
    static int bearingSector(float playerYaw,double dx,double dz){
        float relative=Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-dx,dz))-playerYaw);
        return Math.floorMod(Math.round(relative/45F),8);
    }
    private static void bearing(GuiGraphicsExtractor g,Minecraft mc,BlockPos direction,int x,int y,int c){
        double dx=direction.getX()+.5-mc.player.getX(),dz=direction.getZ()+.5-mc.player.getZ();
        if(Math.hypot(dx,dz)<1.5){g.fill(x-2,y-2,x+3,y+3,c);return;}
        int sector=bearingSector(mc.player.getYRot(),dx,dz);
        g.pose().pushMatrix();g.pose().translate(x,y);
        g.pose().rotate((float)Math.toRadians(sector*45));
        // Pixel chevron with stem; not color-only, never dependent on a particle setting.
        g.fill(-1,-6,2,5,c);g.fill(-3,-4,-1,-1,c);g.fill(2,-4,4,-1,c);
        g.fill(-5,-1,-3,1,c);g.fill(4,-1,6,1,c);
        g.pose().popMatrix();
    }
    private static final class BriefLayout {
        final Font font;final Language language;final int width,chapter;final String place,action;final boolean expanded;
        final List<FormattedCharSequence> placeLines,actionLines,storyLines;
        final FormattedCharSequence heading;
        private InputConstants.Key keyCode;private KeyModifier modifier;
        private FormattedCharSequence keyText;
        BriefLayout(Font font,Language language,int width,int chapter,String place,String action,boolean expanded){
            this.font=font;this.language=language;this.width=width;this.chapter=chapter;this.place=place;this.action=action;this.expanded=expanded;
            heading=(chapter==0?jtr("return_title"):jtr("chapter",chapter)).getVisualOrderText();
            placeLines=font.split(jtr(place),width-16);
            actionLines=font.split(jtr(action),width-16);
            storyLines=expanded&&chapter>0?font.split(jtr("story."+chapter),width-16):List.of();
        }
        boolean matches(Font f,Language l,int w,int c,String p,String a,boolean ex){
            return font==f&&language==l&&width==w&&chapter==c&&place.equals(p)&&action.equals(a)&&expanded==ex;
        }
        FormattedCharSequence key(){
            var code=KEY.getKey();var mod=KEY.getKeyModifier();
            if(keyText==null||!code.equals(keyCode)||mod!=modifier){
                keyCode=code;modifier=mod;
                keyText=jtr("key_hint",KEY.getTranslatedKeyMessage()).getVisualOrderText();
            }
            return keyText;
        }
    }
    private static BriefLayout brief;
    private static void compact(GuiGraphicsExtractor g,Minecraft mc,int chapter,String place,String action,BlockPos destination,BlockPos direction,boolean routeGuided,boolean expanded){
        var font=mc.font;
        int available=Math.max(1,g.guiWidth()-18);
        int w=Math.min(available,expanded?Math.min(240,Math.max(164,g.guiWidth()/2)):Math.min(176,Math.max(122,g.guiWidth()/3)));
        int x=9,y=16;
        // Don't draw a panel outside the usable Minecraft GUI at exceptional small window scales.
        if(w<80||g.guiHeight()<72)return;
        var lang=Language.getInstance();
        if(brief==null||!brief.matches(font,lang,w,chapter,place,action,expanded))
            brief=new BriefLayout(font,lang,w,chapter,place,action,expanded);
        var l=brief;
        int foot=destination!=null&&direction!=null?12:0;
        int extras=expanded&&g.guiHeight()>150?12:0;
        int storyCount=Math.min(l.storyLines.size(),Math.max(0,(g.guiHeight()-y-56-foot-extras-l.actionLines.size()*10)/10));
        int maxRows=Math.max(0,(g.guiHeight()-y-35-foot-extras-storyCount*10)/10);
        int pn=Math.min(Math.min(2,l.placeLines.size()),Math.max(0,maxRows-1));
        int an=Math.min(Math.max(0,maxRows-pn),l.actionLines.size());
        int h=31+(pn+an+storyCount)*10+foot+extras;
        if(y+h>g.guiHeight()-4)return;
        g.fill(x,y,x+w,y+h,0xd711192b);
        g.fill(x,y,x+2,y+h,0xffedc475);
        g.text(font,l.heading,x+8,y+5,0xffffda8b);
        int row=y+17;
        for(int i=0;i<storyCount;i++){g.text(font,l.storyLines.get(i),x+8,row,0xffccbda8);row+=10;}
        for(int i=0;i<pn;i++){g.text(font,l.placeLines.get(i),x+8,row,0xffc4e7ef);row+=10;}
        for(int i=0;i<an;i++){g.text(font,l.actionLines.get(i),x+8,row,0xfff0f5ff);row+=10;}
        if(foot!=0){
            bearing(g,mc,direction,x+15,row+5,0xfff4d184);
            int dist=(int)Math.round(Math.hypot(destination.getX()+.5-mc.player.getX(),destination.getZ()+.5-mc.player.getZ()));
            Component distText=dist<=3?jtr("near"):tr("distance",dist);
            g.text(font,distText,x+25,row,0xffa7e5ff);
            Component label=jtr(routeGuided?"route":"bearing");
            if(font.width(distText)+font.width(label)+35<w)
                g.text(font,label,x+w-font.width(label)-7,row,0xffd0d7e5);
            row+=12;
        }
        g.text(font,l.key(),x+8,row+1,0xffd0d7e5);
        if(extras!=0){
            row+=12;
            if(destination!=null)g.text(font,Component.literal("X "+destination.getX()+(action.equals("detail.defense")?"":"   Y "+destination.getY())+"   Z "+destination.getZ()),x+8,row,0xffa7e5ff);
            else g.text(font,jtr("journal_cmd"),x+8,row,0xffd0d7e5);
        }
    }
    static void draw(GuiGraphicsExtractor g) {
        var mc=Minecraft.getInstance();
        if(mode==2||!active(mc)||mc.options.hideGui||mc.screen!=null)return;
        boolean upper=mc.level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL);
        int n=selected(mc);
        if(upper&&state!=null&&n<11){
            if(mode==1){
                compact(g,mc,cityChapter(n),"city_place."+n,"city_detail."+n,target,bearingTarget(mc),!route.isEmpty(),true);
                return;
            }
            compact(g,mc,cityChapter(n),"city_place."+n,"city_action."+n,target,bearingTarget(mc),!route.isEmpty(),false);
            return;
        }
        JourneyHint late=validJourney(mc);
        if(late!=null){
            String key=late.displayKey(mc.player.blockPosition());
            compact(g,mc,late.chapter(),"goal."+key,(mode==1?"detail.":"action.")+key,
                late.target(),passage(mc,late),late.layer()==JourneyHint.Layer.LOWER&&late.target()!=null&&!late.target().equals(passage(mc,late)),mode==1);
        }else if(upper&&state!=null){
            if(mode==1 || mc.player.tickCount-completedAt<=160)drawCityJournal(g,mc);
            else compact(g,mc,5,"city_complete","city_continue",null,null,false,false);
        }
    }
    // The lower city is a single north-south hall with perpendicular doorways, not a straight bearing through stone.
    private static BlockPos passage(Minecraft mc,JourneyHint hint){
        BlockPos target=hint.target();
        if(hint.layer()!=JourneyHint.Layer.LOWER||target==null)return target;
        BlockPos p=mc.player.blockPosition();
        int a=door(p),b=door(target);
        if(a==b&&a!=0)return target;
        if(a!=0&&Math.abs(p.getX())>2){
            if(Math.abs(p.getZ()-a)>1)return new BlockPos(p.getX(),p.getY(),a);
            return new BlockPos(0,p.getY(),a);
        }
        if(b!=0&&Math.abs(p.getZ()-b)>1)return new BlockPos(0,p.getY(),b);
        return target;
    }
    private static int door(BlockPos p){
        if(p.getX()<=-3&&p.getZ()>=77&&p.getZ()<=95)return 86;
        if(p.getX()>=3&&p.getZ()>=57&&p.getZ()<=73)return 65;
        if(p.getX()<=-3&&p.getZ()>=30&&p.getZ()<=51)return 40;
        return 0;
    }
    private static int cityChapter(int n){
        int i=0;while(i<4&&n>=FIRST[i+1])i++;return i+1;
    }
}
