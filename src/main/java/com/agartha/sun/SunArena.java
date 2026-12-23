package com.agartha.sun;

import com.agartha.Agartha;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SunArena {
    private SunArena(){}
    public static final ResourceKey<Level> LEVEL=ResourceKey.create(Registries.DIMENSION,Identifier.fromNamespaceAndPath(Agartha.MODID,"solar_core"));
    public static final int FLOOR=35, Y=36, R=19;
    public static BlockPos center(SunBoss.Kind k){
        return new BlockPos(switch(k){case SKALD->8;case HELION->264;case NAMELESS->520;},Y,8);
    }
    public static SunBoss.Kind containing(BlockPos p){
        for(var k:SunBoss.Kind.values())if(inside(k,p.getCenter()))return k;
        return null;
    }
    public static boolean inside(SunBoss.Kind k,Vec3 v){
        BlockPos c=center(k);
        return Math.abs(v.x-c.getX()-.5)<=R && Math.abs(v.z-c.getZ()-.5)<=R && v.y>=Y-5 && v.y<=Y+19;
    }
    public static AABB bounds(SunBoss.Kind k){
        var c=center(k);return new AABB(c.getX()-R,Y-5,c.getZ()-R,c.getX()+R+1,Y+20,c.getZ()+R+1);
    }
    public static BlockPos landing(SunBoss.Kind k){return center(k).south(15);}
    public static BlockPos challenge(SunBoss.Kind k){return center(k).south(12);}
    public static BlockPos exit(SunBoss.Kind k){return center(k).south(18);}
    public static BlockPos lore(){return center(SunBoss.Kind.NAMELESS).north(15);}
    public static BlockPos node(SunBoss.Kind k,int i){
        return center(k).relative(new Direction[]{Direction.NORTH,Direction.EAST,Direction.WEST}[i],12);
    }
    public static boolean loaded(ServerLevel l,int x,int z){return l.getChunkSource().getChunkNow(x>>4,z>>4)!=null;}
    public static boolean loaded(ServerLevel l,BlockPos p){return loaded(l,p.getX(),p.getZ());}
    public static boolean loadedBox(ServerLevel l,AABB b){
        for(int x=(int)Math.floor(b.minX)>>4;x<=((int)Math.floor(b.maxX)>>4);x++)
            for(int z=(int)Math.floor(b.minZ)>>4;z<=((int)Math.floor(b.maxZ)>>4);z++)
                if(l.getChunkSource().getChunkNow(x,z)==null)return false;
        return true;
    }
    public static boolean active(ServerLevel l,SunBoss.Kind k){
        if(!loadedBox(l,bounds(k)))return false;
        var c=center(k);
        for(int dx:new int[]{-16,0,16})for(int dz:new int[]{-16,0,16})
            if(!l.isPositionEntityTicking(c.offset(dx,0,dz)))return false;
        return true;
    }
    public static boolean solidFloor(ServerLevel l,BlockPos p){
        if(!loaded(l,p)||!l.isInWorldBounds(p.below())||!l.isInWorldBounds(p.above(3))||!l.getWorldBorder().isWithinBounds(p))return false;
        var below=l.getBlockState(p.below());
        boolean support=Block.isFaceFull(below.getCollisionShape(l,p.below()),Direction.UP);
        if(below.is(Blocks.SNOW)){
            BlockPos back=p.below(2);
            var b=l.getBlockState(back);
            support=b.getFluidState().isEmpty()&&Block.isFaceFull(b.getCollisionShape(l,back),Direction.UP);
        }
        return support&&below.getFluidState().isEmpty()&&!below.is(Blocks.CACTUS)&&!below.is(Blocks.MAGMA_BLOCK)
            &&!below.is(Blocks.CAMPFIRE)&&!below.is(Blocks.SOUL_CAMPFIRE)&&!below.is(Blocks.POWDER_SNOW)&&!below.is(Blocks.WITHER_ROSE);
    }
    public static boolean safe(ServerLevel l,Entity e){
        var b=e.getBoundingBox();
        return loadedBox(l,b)&&l.isPositionEntityTicking(e.blockPosition())&&l.getWorldBorder().isWithinBounds(b)
            &&l.noCollision(e,b)&&!l.containsAnyLiquid(b);
    }
    public static Vec3 clamp(SunBoss.Kind k,Vec3 v,double radius){
        var c=center(k);double x=c.getX()+.5,z=c.getZ()+.5;
        return new Vec3(Math.clamp(v.x,x-radius,x+radius),v.y,Math.clamp(v.z,z-radius,z+radius));
    }
}
