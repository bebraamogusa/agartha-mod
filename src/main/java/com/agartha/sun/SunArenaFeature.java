package com.agartha.sun;

import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.FrontierBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Three physically separated chambers; only the origin chunk is written, only in the new dimension. */
final class SunArenaFeature extends Feature<NoneFeatureConfiguration> {
    SunArenaFeature(){super(NoneFeatureConfiguration.CODEC);}
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
        WorldGenLevel w=ctx.level();
        if(!w.getLevel().dimension().equals(SunArena.LEVEL))return false;
        int x0=ctx.origin().getX()&~15,z0=ctx.origin().getZ()&~15;
        boolean any=false;
        for(var k:SunBoss.Kind.values()){
            BlockPos center=SunArena.center(k);
            int cx=center.getX(),cz=center.getZ(),R=SunArena.R+1;
            if(x0>cx+R||x0+15<cx-R||z0>cz+R||z0+15<cz-R)continue;
            for(int x=x0;x<x0+16;x++)for(int z=z0;z<z0+16;z++){
                int dx=x-cx,dz=z-cz,edge=Math.max(Math.abs(dx),Math.abs(dz));
                if(edge>R)continue;
                any=true;
                BlockState floor=k==SunBoss.Kind.SKALD?FrontierBlocks.ETERNAL_ICE.get().defaultBlockState():
                    k==SunBoss.Kind.NAMELESS?Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState():AgarthaBlocks.MARBLE.get().defaultBlockState();
                if(Math.abs(dx)==Math.abs(dz)||edge==17||dx==0||dz==0)
                    floor=k==SunBoss.Kind.SKALD?Blocks.PACKED_ICE.defaultBlockState():
                        k==SunBoss.Kind.NAMELESS?AgarthaBlocks.ANCIENT_BRONZE.get().defaultBlockState():AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState();
                if(dx==0&&dz==0)floor=AgarthaBlocks.STAR_MOSAIC.get().defaultBlockState();
                write(w,x,SunArena.FLOOR,z,floor);
                if(k==SunBoss.Kind.SKALD&&edge<=12){
                    write(w,x,31,z,Blocks.DEEPSLATE_TILES.defaultBlockState());
                    for(int y=32;y<=34;y++)write(w,x,y,z,Blocks.WATER.defaultBlockState());
                    if(dx==0||dz==0)write(w,x,35,z,FrontierBlocks.ETERNAL_ICE.get().defaultBlockState());
                }
                BlockState wall=k==SunBoss.Kind.NAMELESS?Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState():
                    k==SunBoss.Kind.SKALD?Blocks.BLUE_ICE.defaultBlockState():AgarthaBlocks.BRICKS.get().defaultBlockState();
                if(edge==R){
                    for(int y=SunArena.Y;y<=54;y++){
                        BlockState s=(y==39||y==49||((x+z)&7)==0&&y==44)?
                            (k==SunBoss.Kind.HELION?AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState():AgarthaBlocks.ANCIENT_BRONZE.get().defaultBlockState()):wall;
                        write(w,x,y,z,s);
                    }
                }
                // Opaque ceiling with narrow light seams (the chamber is independent of the surface).
                write(w,x,54,z,edge==14&&((dx+dz)&3)==0?Blocks.OCHRE_FROGLIGHT.defaultBlockState():wall);
                // Twelve pillars outside the combat ring; no path obstruction at the pylon pads.
                if((Math.abs(dx)==16&&(dz%8==0))||(Math.abs(dz)==16&&(dx%8==0))){
                    for(int y=36;y<=43;y++)write(w,x,y,z,y==43?AgarthaBlocks.LANTERN.get().defaultBlockState():
                        k==SunBoss.Kind.SKALD?Blocks.AMETHYST_BLOCK.defaultBlockState():AgarthaBlocks.SOLAR_COLUMN.get().defaultBlockState());
                }
                if(x==SunArena.landing(k).getX()&&z==SunArena.landing(k).getZ())
                    write(w,x,35,z,AgarthaBlocks.STAR_MOSAIC.get().defaultBlockState());
                if(x==SunArena.challenge(k).getX()&&z==SunArena.challenge(k).getZ())
                    write(w,x,36,z,AgarthaBlocks.RUNIC_TILE.get().defaultBlockState());
                if(x==SunArena.exit(k).getX()&&z==SunArena.exit(k).getZ())
                    write(w,x,36,z,Blocks.LODESTONE.defaultBlockState());
                if(k==SunBoss.Kind.HELION){
                    for(int i=0;i<3;i++)if(x==SunArena.node(k,i).getX()&&z==SunArena.node(k,i).getZ()){
                        write(w,x,36,z,AgarthaBlocks.RUNIC_TILE.get().defaultBlockState());
                        write(w,x,35,z,Blocks.GOLD_BLOCK.defaultBlockState());
                    }
                    // A three-dimensional luminous sphere above the golem, with a surrounding bronze ring.
                    if(dx*dx+dz*dz<=42){
                        for(int y=45;y<=53;y++){
                            int n=dx*dx+dz*dz+(y-49)*(y-49);
                            if(n<=16)write(w,x,y,z,n<=6?Blocks.GLOWSTONE.defaultBlockState():Blocks.OCHRE_FROGLIGHT.defaultBlockState());
                            else if(Math.abs(y-49)<=1&&dx*dx+dz*dz>=30&&dx*dx+dz*dz<=40)
                                write(w,x,y,z,AgarthaBlocks.ANCIENT_BRONZE.get().defaultBlockState());
                        }
                    }
                } else if(k==SunBoss.Kind.NAMELESS&&x==SunArena.lore().getX()&&z==SunArena.lore().getZ()){
                    write(w,x,36,z,Blocks.CHISELED_BOOKSHELF.defaultBlockState());
                }
            }
        }
        return any;
    }
    private static void write(WorldGenLevel w,int x,int y,int z,BlockState s){
        BlockPos p=new BlockPos(x,y,z);
        if(w.ensureCanWrite(p))w.setBlock(p,s,2);
    }
}
