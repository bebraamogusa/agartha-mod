package com.agartha.client;

import com.agartha.teleport.AgarthaTeleport;
import com.agartha.worldgen.QuestState;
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
    private static int mode,completedAt;
    private static BlockPos target;
    private static List<BlockPos> route=List.of();
    private static final int[] FIRST={0,1,3,4,8,11};
    private static BlockPos lastStart,lastVia;
    private static int planned;
    private static HudLayout layout;
    static void reset(){lastStart=null;state=null;target=null;route=List.of();completedAt=0;layout=null;}
    static void update(QuestState next) {
        if(state==null || next.bits()!=state.bits()) {
            target=null;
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
            String raw=Integer.bitCount(bits)+" / 11";
            countWidth=font.width(raw);
            count=language.getVisualOrder(FormattedText.of(raw));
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
        return mc.player!=null && mc.level!=null && mc.level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL);
    }
    static void tick(Minecraft mc) {
        if(!active(mc)){reset();return;}
        while(KEY.consumeClick()) {mode=(mode+1)%3;target=null;}
        if(state==null || mode==2 || mc.screen!=null || mc.options.hideGui) return;
        int n=state.next();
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
    static void draw(GuiGraphicsExtractor g) {
        var mc=Minecraft.getInstance();
        if(state==null || mode==2 || !active(mc) || mc.options.hideGui || mc.screen!=null) return;
        int n=state.next();
        if(n>=11 && mode==0 && mc.player.tickCount-completedAt>160) return;
        int w=Math.min(205,g.guiWidth()-22),x=9,y=16;
        var font=mc.font;
        var language=Language.getInstance();
        if(layout==null || !layout.matches(font,language,w,n,state.bits()))
            layout=new HudLayout(font,language,w,n,state.bits());
        var display=layout;
        display.updateKey();
        var lines=display.lines;
        int height=39+lines.size()*10+(mode==1?61:0);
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
    }
}
