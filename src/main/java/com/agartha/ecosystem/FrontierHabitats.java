package com.agartha.ecosystem;

import com.agartha.teleport.AgarthaTeleport;
import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.FrontierBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** One settlement per durable slot. Old worlds without the actual landmarks stay empty. */
final class FrontierHabitats {
    private record Site(int x,int z,String biome){}
    private static final Site[] SITES={
        new Site(-856,-3,"crystal_caves"),new Site(-856,3,"crystal_caves"),
        new Site(-857,8,"crystal_caves"),new Site(-855,8,"crystal_caves"),
        new Site(-55,-824,"frozen_lake"),new Site(55,-824,"frozen_lake"),
        new Site(8,1288,"floating_islands"),new Site(8,1288,"floating_islands")
    };
    private static final class Ledger extends SavedData {
        private int mask;
        // Purely transient retry throttle: never persisted or counted as a settled slot.
        private final long[] nextAttempt=new long[SITES.length];
        private Ledger(){this(0);}
        private Ledger(int mask){this.mask=mask;}
        private static final Codec<Ledger> CODEC=RecordCodecBuilder.create(i ->
            i.group(Codec.INT.optionalFieldOf("settled",0).forGetter(l->l.mask)).apply(i,Ledger::new));
        private static final SavedDataType<Ledger> TYPE=new SavedDataType<>(
            Identifier.fromNamespaceAndPath("agartha","frontier_species"),Ledger::new,CODEC);
        boolean has(int bit){return (mask & 1<<bit)!=0;}
        boolean mayAttempt(int bit,long now){
            if(now<nextAttempt[bit])return false;
            nextAttempt[bit]=now+200;return true;
        }
        void mark(int bit){mask|=1<<bit;setDirty();}
    }


    private static BlockPos anchor(ServerLevel l,Site site,int i){
        int x=site.x,z=site.z;
        var chunk=l.getChunkSource().getChunkNow(x>>4,z>>4);
        if(chunk==null)return null;
        for(int y=switch(i/2){case 0 -> 79;case 1 -> 81;case 2 -> 71;default -> 170;};
            y<=switch(i/2){case 0 -> 91;case 1 -> 82;case 2 -> 71;default -> 205;};y++){
            BlockPos p=new BlockPos(x,y,z);
            var state=chunk.getBlockState(p);
            BlockPos at=switch(i/2){
                case 0 -> state.is(FrontierBlocks.CRYSTAL_CLUSTER.get())&&chunk.getBlockState(p.below()).is(Blocks.AMETHYST_BLOCK)
                    &&chunk.getBlockState(p.above()).isAir()&&chunk.getBlockState(p.above(2)).isAir()?p.above(2):null;
                case 1 -> state.is(Blocks.WATER)&&chunk.getBlockState(p.below()).is(FrontierBlocks.ETERNAL_ICE.get())?p:null;
                case 2 -> (state.is(Blocks.PACKED_ICE)||state.is(FrontierBlocks.ETERNAL_ICE.get()))&&chunk.getBlockState(p.below()).is(Blocks.WATER)
                    &&chunk.getBlockState(p.above()).isAir()&&chunk.getBlockState(p.above(2)).isAir()?p.above():null;
                default -> state.is(AgarthaBlocks.STAR_MOSAIC.get())?p.above(i==6?8:12):null;
            };
            if(at!=null&&l.isInWorldBounds(at)&&l.isPositionEntityTicking(at)&&chunk.getNoiseBiome(x>>2,at.getY()>>2,z>>2)
                .unwrapKey().map(k->k.identifier().equals(Identifier.fromNamespaceAndPath("agartha",site.biome))).orElse(false))return at;
        }
        return null;
    }

    static void nearby(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p)||!p.isAlive()||p.isSpectator()
            ||!p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            ||Math.floorMod(p.tickCount+p.getId(),100)!=0)return;
        ServerLevel l=p.level();
        Ledger ledger=null;
        for(int i=0;i<SITES.length;i++){
            Site s=SITES[i];
            double dx=p.getX()-s.x,dz=p.getZ()-s.z;
            if(dx*dx+dz*dz>80*80||!AgarthaFauna.loaded(l,s.x,s.z))continue;
            if(ledger==null)ledger=l.getDataStorage().computeIfAbsent(Ledger.TYPE);
            if(ledger.has(i)||!ledger.mayAttempt(i,l.getGameTime()))continue;
            BlockPos at=anchor(l,s,i);
            if(at==null)continue;
            int slot=200+i;
            var id=java.util.UUID.nameUUIDFromBytes(("agartha:frontier_species:"+slot).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            var type=switch(i/2){
                case 0 -> AgarthaFauna.CRYSTAL_MOTH.get();
                case 1 -> AgarthaFauna.GLASSFIN.get();
                case 2 -> AgarthaFauna.WINTER_HARE.get();
                default -> AgarthaFauna.CLOUD_RAY.get();
            };
            var existing=l.getEntity(id);
            if(existing!=null){
                // Only recover the exact occupant; a foreign entity with a matching UUID is not a settlement.
                if(existing instanceof FrontierAnimal f&&f.habitatSlot()==slot&&f.getType()==type){
                    if(f.roost()==null)f.establishRoost(f.blockPosition());
                    ledger.mark(i);
                }
                continue;
            }
            FrontierAnimal mob=type.create(l,EntitySpawnReason.STRUCTURE);
            if(mob==null)continue;
            mob.setPos(at.getX()+.5,at.getY(),at.getZ()+.5);
            mob.setUUID(id);mob.assignHabitatSlot(slot);mob.establishRoost(at);
            if(LocalFlight.entirelyInChunk(mob.getBoundingBox(),at)&&AgarthaFauna.loadedBox(l,mob.getBoundingBox())
                &&l.isPositionEntityTicking(at)&&l.noCollision(mob,mob.getBoundingBox())
                &&(mob instanceof FrontierAnimal.Glassfin ? mob.fullyInHabitatWater(l) : !l.containsAnyLiquid(mob.getBoundingBox()))
                &&l.getWorldBorder().isWithinBounds(mob.getBoundingBox())&&l.addFreshEntity(mob))ledger.mark(i);
        }
    }
}
