package com.agartha.worldgen;

import com.agartha.lower.LowerAgartha;
import com.agartha.sun.SunArena;
import com.agartha.teleport.AgarthaTeleport;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Optional read-only presentation snapshot. Nothing in this packet grants progress or requests chunks. */
public record JourneyHint(Layer layer,int chapter,Goal goal,BlockPos target,boolean open) implements CustomPacketPayload {
    public static final Type<JourneyHint> TYPE=new Type<>(Identifier.fromNamespaceAndPath("agartha","journey_hint"));
    public static final StreamCodec<FriendlyByteBuf,JourneyHint> CODEC=CustomPacketPayload.codec((p,b)->{
        b.writeEnum(p.layer);b.writeVarInt(p.chapter);b.writeEnum(p.goal);
        b.writeBoolean(p.target!=null);if(p.target!=null)b.writeBlockPos(p.target);
        b.writeBoolean(p.open);
    },b->new JourneyHint(b.readEnum(Layer.class),b.readVarInt(),b.readEnum(Goal.class),
        b.readBoolean()?b.readBlockPos():null,b.readBoolean()));
    @Override public Type<JourneyHint> type(){return TYPE;}
    public JourneyHint {
        if(chapter<0||chapter>13)throw new IllegalArgumentException("Invalid journey chapter");
        if(layer==Layer.NONE||goal==Goal.NONE)target=null;
    }
    /** Keep the dev4 wire protocol: old ordinals and packet layout are unchanged. */
    public String displayKey(){
        if(target!=null){
            if(goal==Goal.CAVE_ROAD&&target.equals(com.agartha.lower.ServiceRecords.GATE))return "listen";
            if(goal==Goal.CAVE_CHAMBER&&target.equals(com.agartha.lower.ServiceRecords.ARRIVAL))return "manifest";
            if(goal==Goal.EXPEDITION&&target.equals(com.agartha.lower.ServiceRecords.RIM))return "dispatch";
            if(goal==Goal.FORGE&&target.equals(com.agartha.lower.LowerDungeon.CACHE_POSITIONS[0]))return "kit_ruins";
            if(goal==Goal.FORGE&&target.equals(com.agartha.lower.LowerDungeon.CACHE_POSITIONS[1]))return "kit_crypt";
            if(goal==Goal.FORGE&&target.equals(com.agartha.lower.LowerDungeon.FORGE.west()))return "dial_collar";
            if(goal==Goal.FORGE&&target.equals(com.agartha.lower.LowerDungeon.FORGE.east()))return "dial_lens";
            if(goal==Goal.DEFENSE&&target.equals(com.agartha.lower.ServiceRecords.RIM.above()))return "signal";
            if(goal==Goal.LAKE_GATE&&target.equals(com.agartha.lower.ServiceRecords.RIM.above()))return "ice_line";
        }else if(goal==Goal.DEFENSE)return "defend_active";
        return goal.key();
    }
    public String displayKey(BlockPos viewer){
        if(layer==Layer.CORE&&(goal==Goal.ARENA_CHALLENGE||goal==Goal.ARENA_FIGHT)){
            var k=com.agartha.sun.SunArena.containing(target!=null?target:viewer);
            if(k!=null)return goal.key()+"_"+k.name().toLowerCase(java.util.Locale.ROOT);
        }
        return displayKey();
    }
    public JourneyHint opened(boolean value){return new JourneyHint(layer,chapter,goal,target,value);}
    public static JourneyHint none(Layer layer){return new JourneyHint(layer,0,Goal.NONE,null,false);}
    public enum Layer { NONE,UPPER,LOWER,CORE;
        public static Layer of(ResourceKey<Level> key){
            if(key.equals(AgarthaTeleport.AGARTHA_LEVEL))return UPPER;
            if(key.equals(LowerAgartha.LOWER_LEVEL))return LOWER;
            if(key.equals(SunArena.LEVEL))return CORE;
            return NONE;
        }
    }
    public enum Goal {
        NONE,CAVE_ROAD,CAVE_CHAMBER,EXPEDITION,LIFT_DOWN,LIFT_ARRIVAL,LIFT_UP,
        RUINS,CRYPT,ARCHIVE,RESTORE,FORGE,DEFENSE,LAKE_GATE,CORE_GATE,FINAL_GATE,
        ARENA_CHALLENGE,ARENA_FIGHT,ARENA_EXIT,PRICE,COMPLETE;
        public String key(){return name().toLowerCase(java.util.Locale.ROOT);}
    }
}
