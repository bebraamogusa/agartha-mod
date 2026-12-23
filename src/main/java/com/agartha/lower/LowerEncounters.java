package com.agartha.lower;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.core.Direction;

public final class LowerEncounters {
    private LowerEncounters(){}
    private static final java.util.List<Supplier<? extends EntityType<? extends LowerMonster>>> TYPES=java.util.List.of(
        LowerMobs.CORRUPTED_GUARDIAN,LowerMobs.ICE_WRAITH,LowerMobs.LIGHT_EATER,
        LowerMobs.CRYSTAL_SPIDER,LowerMobs.FORGOTTEN_AUTOMATON,LowerMobs.AGARTHA_SHADOW);
    private static class Ledger extends SavedData{
        private int settled; Ledger(){this(0);} Ledger(int n){settled=n;}
        private final long[] retryAfter=new long[TYPES.size()];
        boolean has(int i){return (settled&(1<<i))!=0;}
        boolean allSettled(){int all=(1<<TYPES.size())-1;return (settled&all)==all;}
        boolean retryReady(int i,long now){return now>=retryAfter[i];}
        void delayRetry(int i,long now){retryAfter[i]=now+120;}
        void mark(int i){if(!has(i)){settled|=1<<i;setDirty();}}
    }
    private static final Codec<Ledger> CODEC=RecordCodecBuilder.create(i->i.group(Codec.INT.optionalFieldOf("settled",0).forGetter(l->l.settled)).apply(i,Ledger::new));
    private static final SavedDataType<Ledger> DATA=new SavedDataType<>(Identifier.fromNamespaceAndPath("agartha","lower_encounters"),Ledger::new,CODEC);
    public static UUID encounterId(int i){return UUID.nameUUIDFromBytes(("agartha:lower/encounter/"+i).getBytes(StandardCharsets.UTF_8));}
    private static final UUID[] IDS=java.util.stream.IntStream.range(0,TYPES.size()).mapToObj(LowerEncounters::encounterId).toArray(UUID[]::new);
    static void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p)||!p.isAlive()||p.isSpectator()||
            !p.level().dimension().equals(LowerAgartha.LOWER_LEVEL)||
            p.level().getDifficulty()==Difficulty.PEACEFUL||Math.floorMod(p.tickCount+p.getId(),60)!=0)return;
        ServerLevel level=p.level();
        Ledger ledger=null;long now=level.getGameTime();
        for(int i=0;i<TYPES.size();i++){
            BlockPos at=LowerDungeon.ENCOUNTERS[i];
            if((ledger!=null&&ledger.has(i))||p.distanceToSqr(at.getX()+.5,at.getY()+.5,at.getZ()+.5)>38*38||!loaded(level,at)||!level.isPositionEntityTicking(at))continue;
            if(ledger==null)ledger=level.getDataStorage().computeIfAbsent(DATA);
            if(ledger.allSettled())return;
            if(ledger.has(i)||!ledger.retryReady(i,now))continue;
            var old=level.getEntity(IDS[i]);
            if(old instanceof LowerMonster m&&m.encounterSlot()==i){ledger.mark(i);continue;}
            if(old!=null){ledger.delayRetry(i,now);continue;}
            if(!LowerDungeon.planned(at.getX(),at.getY()-1,at.getZ()).equals(level.getBlockState(at.below()))||
                !Block.isFaceFull(level.getBlockState(at.below()).getCollisionShape(level,at.below()),Direction.UP)){
                ledger.delayRetry(i,now);continue;
            }
            LowerMonster mob=TYPES.get(i).get().create(level,EntitySpawnReason.STRUCTURE);
            if(mob==null){ledger.delayRetry(i,now);continue;}
            mob.setUUID(IDS[i]);mob.snapTo(at,0,0);mob.establishEncounter(i,at);
            if(!loadedBox(level,mob.getBoundingBox()))continue;
            if(!level.getWorldBorder().isWithinBounds(mob.getBoundingBox())
                ||!level.noCollision(mob)||level.containsAnyLiquid(mob.getBoundingBox())){
                ledger.delayRetry(i,now);continue;
            }
            if(level.addFreshEntity(mob))ledger.mark(i);
            else ledger.delayRetry(i,now);
        }
    }
    private static boolean loaded(ServerLevel level,BlockPos p){return level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null;}
    private static boolean loadedBox(ServerLevel level,AABB box){
        for(int x=(int)Math.floor(box.minX)>>4;x<=(int)Math.floor(box.maxX)>>4;x++)
            for(int z=(int)Math.floor(box.minZ)>>4;z<=(int)Math.floor(box.maxZ)>>4;z++)
                if(level.getChunkSource().getChunkNow(x,z)==null)return false;
        return true;
    }
}
