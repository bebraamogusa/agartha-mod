package com.agartha.lower;

import com.agartha.sun.ServiceLine;
import com.agartha.teleport.AgarthaTeleport;
import com.agartha.worldgen.Archive;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;

/** A local alternative, not a change to the original advancement prerequisites. Nothing is placed or retrogen'd. */
public final class ServiceRecords {
    public static final BlockPos GATE=new BlockPos(5,93,135), ARRIVAL=new BlockPos(-3,93,156), RIM=LowerAgartha.UPPER_PANEL;
    private static final Identifier LOG=Identifier.fromNamespaceAndPath("agartha","expedition/service_record");
    private ServiceRecords(){}
    public static boolean knows(ServerPlayer p,String key){
        var a=p.level().getServer().getAdvancements().get(LOG); if(a==null)return false;
        var c=p.getAdvancements().getOrStartProgress(a).getCriterion(key);
        return c!=null&&c.isDone();
    }
    private static boolean note(ServerPlayer p,String key){
        var a=p.level().getServer().getAdvancements().get(LOG);
        return a!=null&&p.getAdvancements().award(a,key);
    }
    public static void say(ServerPlayer p,String key){
        p.sendSystemMessage(Component.translatable("service.agartha."+key).withStyle(ChatFormatting.AQUA));
    }
    static void welcome(ServerPlayer p){
        if(!knows(p,"welcome")&&note(p,"welcome")&&!LowerQuest.oldComplete(p))say(p,"welcome");
    }
    static void pulse(ServerPlayer p,BlockPos pos,boolean deep){
        var l=p.level();
        l.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.58f,deep?.7f:1.55f);
        l.sendParticles(ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+.65,pos.getZ()+.5,9,.16,.28,.16,.012);
    }
    // Called after reach, hand and living checks. Also reject repeated remote/invalid calls independently.
    public static boolean use(ServerPlayer p,BlockPos pos){
        var l=p.level();
        if(!p.isAlive()||p.isRemoved()||p.isSpectator()||p.getEyePosition().distanceToSqr(pos.getCenter())>36||!l.hasChunkAt(pos))return false;
        if(l.dimension().equals(LowerAgartha.LOWER_LEVEL)){
            if(!LowerQuest.complete(p,8)||LowerQuest.complete(p,10))return false;
            if((pos.equals(LowerDungeon.FORGE.west())||pos.equals(LowerDungeon.FORGE.east()))&&p.isShiftKeyDown()&&p.getMainHandItem().isEmpty()
                &&LowerQuest.complete(p,9)&&hasKit(p)&&l.getBlockState(pos).is(com.agartha.energy.AgarthaMachines.RESONATOR.get())
                &&l.getBlockState(LowerDungeon.FORGE).is(com.agartha.energy.AgarthaMachines.SUN_FORGE.get())){
                String axis=pos.equals(LowerDungeon.FORGE.west())?"collar":"lens";
                int setting=advanceDial(p,axis);
                p.sendSystemMessage(Component.translatable("service.agartha.dial."+axis,"I".repeat(setting)).withStyle(ChatFormatting.GOLD));
                l.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.5f,.5f+setting*.3f);
                for(int i=0;i<setting;i++)l.sendParticles(ParticleTypes.END_ROD,pos.getX()+.5+(i-(setting-1)*.5)*.24,
                    pos.getY()+1.15,pos.getZ()+.5,2,.015,.1,.015,.003);
                return true;
            }
            for(int i=0;i<LowerDungeon.CACHE_POSITIONS.length;i++)if(pos.equals(LowerDungeon.CACHE_POSITIONS[i])&&l.getBlockState(pos).is(Blocks.CHEST)){
                String key=i==0?"collar":"lens";
                if(note(p,key)){say(p,key);pulse(p,pos,false);}
                // Never consume the normal chest-open interaction or change loot. Each explorer sees their own inspection.
                return false;
            }
            return false;
        }
        if(!l.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)||!LowerQuest.oldComplete(p))return false;
        if(!pos.equals(GATE)&&!pos.equals(ARRIVAL)&&!pos.equals(RIM)&&!pos.equals(RIM.above())&&!pos.equals(RIM.below()))return false;
        if(!LowerQuest.complete(p,6)){
            if(pos.equals(GATE)&&Archive.isScreen(l,GATE)&&!p.isShiftKeyDown()){
                note(p,"heard");say(p,"heard");pulse(p,pos,false);return true;
            }
            if(pos.equals(ARRIVAL)&&Archive.isScreen(l,ARRIVAL)&&!p.isShiftKeyDown()){
                if(!knows(p,"heard")){say(p,"silent");return true;}
                if(LowerQuest.award(p,6,"explored")){say(p,"manifest");pulse(p,pos,true);}
                return true;
            }
        }else if(!LowerQuest.complete(p,7)&&(pos.equals(RIM)||pos.equals(RIM.above())||pos.equals(RIM.below()))&&Archive.isScreen(l,RIM)){
            if(pos.equals(RIM.below())){
                if(LowerQuest.award(p,7,"found")){say(p,"answer");pulse(p,pos,true);}
                return true;
            }
            if(pos.equals(RIM.above())){say(p,"wrong");return true;}
            if(pos.equals(RIM)&&!p.isShiftKeyDown()){say(p,"question");return true;}
        }
        return ServiceLine.signal(p,pos);
    }
    /** Vanilla personal criteria persist across restarts/death; dial I is represented by neither flag. No shared machine is retuned. */
    public static int dial(ServerPlayer p,String axis){
        return knows(p,axis+"_iii")?3:knows(p,axis+"_ii")?2:1;
    }
    private static int advanceDial(ServerPlayer p,String axis){
        var a=p.level().getServer().getAdvancements().get(LOG);if(a==null)return 1;
        var book=p.getAdvancements();int next=dial(p,axis)%3+1;
        book.revoke(a,axis+"_ii");book.revoke(a,axis+"_iii");
        if(next>1)note(p,axis+(next==2?"_ii":"_iii"));
        return next;
    }
    public static boolean tuned(ServerPlayer p){return dial(p,"collar")==2&&dial(p,"lens")==3;}
    public static boolean hasKit(ServerPlayer p){return knows(p,"collar")&&knows(p,"lens");}
}
