package com.agartha.sun;

import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.DecorBlocks;
import com.agartha.registry.FrontierBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Three authored, self-contained halls: the Solar Observatory, Frozen
 * Cathedral and Star Vault. This is a pure, chunk-local column plan.
 * Existing chunks and the old encounter/teleport contract are not rewritten.
 */
final class SunArenaFeature extends Feature<NoneFeatureConfiguration> {
    static final int OUTER=SunArena.R+1, BOTTOM=31, TOP=59;
    SunArenaFeature(){super(NoneFeatureConfiguration.CODEC);}

    // Cut the corners outside the actual combat footprint: a boss at (15,15)
    // can still turn and navigate without clipping its bounding box into a wall.
    static boolean footprint(int dx,int dz){
        return Math.max(Math.abs(dx),Math.abs(dz))<=OUTER && Math.abs(dx)+Math.abs(dz)<=36;
    }
    private static boolean shell(int x,int z){
        return !footprint(x-1,z)||!footprint(x+1,z)||!footprint(x,z-1)||!footprint(x,z+1);
    }
    static int roofY(SunBoss.Kind kind,int x,int z){
        int ax=Math.abs(x),az=Math.abs(z),r=Math.max(ax,az);
        return switch(kind){
            // concentric stepped dome: a high central opening around the artificial sun
            case HELION -> r<=5?58:r<=9?56:r<=13?53:r<=16?50:47;
            // pointed north/south vault, interrupted by transverse icy ribs
            case SKALD -> 49 + (OUTER-ax)*9/OUTER;
            // four stepped facets of a dark pyramid, with an inset star at the apex
            case NAMELESS -> 58-Math.min(11,(ax+az)/3);
        };
    }
    private static int sealedRoofTop(SunBoss.Kind kind,int x,int z){
        int y=roofY(kind,x,z);
        // Fill the vertical riser between neighbouring roof tiers. No holes
        // through a stepped vault, irrespective of chunk generation order.
        if(footprint(x-1,z))y=Math.max(y,roofY(kind,x-1,z));
        if(footprint(x+1,z))y=Math.max(y,roofY(kind,x+1,z));
        if(footprint(x,z-1))y=Math.max(y,roofY(kind,x,z-1));
        if(footprint(x,z+1))y=Math.max(y,roofY(kind,x,z+1));
        return y;
    }
    private static BlockState state(Block b){return b.defaultBlockState();}
    private static BlockState floor(SunBoss.Kind kind,int x,int z){
        int ax=Math.abs(x),az=Math.abs(z),r=Math.max(ax,az),d=x*x+z*z;
        // Exact landing, challenge, exit and pylon markers take priority over art.
        if(x==0&&z==15)return state(AgarthaBlocks.STAR_MOSAIC.get());
        if(x==0&&z==0)return state(AgarthaBlocks.STAR_MOSAIC.get());
        if(kind==SunBoss.Kind.HELION&&((x==0&&z==-12)||(z==0&&ax==12)))
            return state(Blocks.GOLD_BLOCK);
        // An arrow-shaped light path from arrival to the rune (flush with floor),
        // then a different cross-shaped light threshold at the return gate.
        if(z>=11&&z<=15 && (x==0 || z==13&&ax==1 || z==14&&ax==2))
            return state(kind==SunBoss.Kind.HELION?AgarthaBlocks.GILDED_MARBLE.get():
                kind==SunBoss.Kind.SKALD?DecorBlocks.FROSTED_MARBLE.full().get():DecorBlocks.LUNAR_BASALT.get());
        if(z>=16&&z<=19&&ax<=2&&(x==0||z==18))
            return state(DecorBlocks.GLACIAL_LIGHT.get());
        // Flush 16 tile-inlaid luminous accents. Ceiling-only fixtures leave
        // the actual y36 combat surface nearly unlit (0 median light for
        // Helion); this spacing covers every central dodge lane. They are
        // part of the arena motifs, never obstacles or gameplay hazards.
        if((ax==4||ax==12)&&(az==4||az==12))
            return state(switch(kind){
                case HELION -> DecorBlocks.SOLAR_LIGHT.get();
                case SKALD -> DecorBlocks.GLACIAL_LIGHT.get();
                case NAMELESS -> DecorBlocks.LUNAR_LIGHT.get();
            });
        return switch(kind){
            case HELION -> {
                // Three sun-dials and radial meridians. Rings are purely visual:
                // they never create elevated hitboxes or imply a static danger.
                if(d<=16)yield state((d==9&&(x==0||z==0))?DecorBlocks.SUN_MOSAIC.get():AgarthaBlocks.GILDED_MARBLE.get());
                if(d>=32&&d<=49||d>=91&&d<=112||d>=236&&d<=280)
                    yield state(AgarthaBlocks.GILDED_MARBLE.get());
                if(r>=17)yield state((x+z)%4==0?DecorBlocks.BRONZE_TILES.full().get():
                    DecorBlocks.SOLAR_MARBLE.full().get());
                if(x==0||z==0||ax==az)yield state(DecorBlocks.SOLAR_MARBLE.full().get());
                // Subtle tile panels, not a random checkerboard.
                yield state((Math.floorMod(x,6)==0||Math.floorMod(z,6)==0)?
                    AgarthaBlocks.MARBLE.get():AgarthaBlocks.POLISHED_MARBLE.get());
            }
            case SKALD -> {
                // The old ±12 basin is still exactly beneath this solid deck.
                // Full-collision glass viewing panes let players see the burrow;
                // broad Eternal Ice causeways and a moonlit ring remain walkable.
                if(r<=12){
                    if(ax<=1||az<=1||r>=11||ax==az)
                        yield state(FrontierBlocks.ETERNAL_ICE.get());
                    yield state((Math.floorDiv(x,5)+Math.floorDiv(z,5))%2==0?
                        AgarthaBlocks.POLAR_GLASS.get():DecorBlocks.AURORITE_GLASS.get());
                }
                if(r==13||r==17)yield state(DecorBlocks.FROSTED_MARBLE.full().get());
                // Outer deck uses the same custom slippery ice; no geometry changed.
                yield state(FrontierBlocks.ETERNAL_ICE.get());
            }
            case NAMELESS -> {
                // Angular fragments of a broken star radiate out from the seal.
                if(d<=16)yield state((d==9&&(x==0||z==0))?DecorBlocks.MOON_MOSAIC.get():DecorBlocks.LUNAR_BASALT.get());
                if(z<=-11&&x==0)yield state(DecorBlocks.LUNAR_LIGHT.get());
                if(ax==az||ax+az==12||ax+az==24)yield state(DecorBlocks.BRONZE_TILES.full().get());
                if(r==16||r==19)yield state(DecorBlocks.LUNAR_BASALT.get());
                if((ax==4||ax==8||ax==12)&&az==ax/2)yield state(AgarthaBlocks.AURORITE.get());
                yield state((Math.floorDiv(x,4)+Math.floorDiv(z,4))%2==0?
                    DecorBlocks.DEEP_BRICKS.full().get():DecorBlocks.LUNAR_BASALT.get());
            }
        };
    }
    private static BlockState wall(SunBoss.Kind kind,int x,int y,int z,int ceiling){
        int a=Math.abs(x),b=Math.abs(z),along=a>b?b:a;
        int bay=Math.floorMod(along,8);
        boolean pilaster=bay==0||bay==1||a+b>=35;
        boolean cornice=y==39||y==ceiling-1;
        switch(kind){
            case HELION:
                if(cornice)return state(AgarthaBlocks.GILDED_MARBLE.get());
                if(pilaster){
                    if(y==36)return state(AgarthaBlocks.SOLAR_COLUMN_BASE.get());
                    if(y==ceiling-2)return state(AgarthaBlocks.SOLAR_COLUMN_CAPITAL.get());
                    return state(AgarthaBlocks.SOLAR_COLUMN.get());
                }
                if(y==42&&bay==4)return state(DecorBlocks.SOLAR_LIGHT.get());
                if(y>=41&&y<=ceiling-3&&bay>=3&&bay<=5)
                    return state((y==41||bay==4&&y==ceiling-3)?AgarthaBlocks.ANCIENT_BRONZE.get():DecorBlocks.CARVED_FRIEZE.get());
                return state(y<=38?DecorBlocks.BRONZE_TILES.full().get():AgarthaBlocks.MARBLE.get());
            case SKALD:
                if(cornice)return state(DecorBlocks.FROSTED_MARBLE.full().get());
                if(pilaster)return state(y%5==1?AgarthaBlocks.AURORITE.get():DecorBlocks.FROSTED_MARBLE.full().get());
                // Arched glaciers in tall vertical bays, luminous ribs visible
                // against a deep blue wall.
                if(bay>=3&&bay<=5&&y>=41&&y<=ceiling-3)
                    return state(y%4==0&&bay==4?DecorBlocks.GLACIAL_LIGHT.get():FrontierBlocks.ETERNAL_ICE.get());
                if(y==38&&bay==4)return state(DecorBlocks.GLACIAL_LIGHT.get());
                return state((y<=38||bay==2||bay==6)?DecorBlocks.FROSTED_MARBLE.full().get():FrontierBlocks.ETERNAL_ICE.get());
            case NAMELESS:
                if(cornice)return state(DecorBlocks.BRONZE_TILES.full().get());
                if(pilaster)return state(y%6==0?DecorBlocks.LUNAR_LIGHT.get():DecorBlocks.LUNAR_BASALT.get());
                if(bay==4&&y>=41&&y<=ceiling-3)return state(y%3==0?DecorBlocks.LUNAR_LIGHT.get():AgarthaBlocks.AURORITE.get());
                if(y==38&&bay==4)return state(DecorBlocks.GLACIAL_LIGHT.get());
                return state(y<=38?AgarthaBlocks.CHISELED_MARBLE.get():DecorBlocks.DEEP_BRICKS.full().get());
        }
        throw new IllegalStateException();
    }
    private static BlockState roof(SunBoss.Kind kind,int x,int y,int z){
        int ax=Math.abs(x),az=Math.abs(z),r=Math.max(ax,az);
        return switch(kind){
            case HELION -> {
                if((ax<=1||az<=1||ax==az)&&r>5&&r%4==0)
                    yield state(DecorBlocks.SOLAR_LIGHT.get());
                if(ax<=1||az<=1||ax==az||r==5||r==9||r==13||r==16)
                    yield state(AgarthaBlocks.GILDED_MARBLE.get());
                yield state(AgarthaBlocks.POLISHED_MARBLE.get());
            }
            case SKALD -> {
                if(az%8==0&&ax%5==0||ax==0&&az%4==0)yield state(DecorBlocks.GLACIAL_LIGHT.get());
                if(az%8==0||ax==0)yield state(DecorBlocks.FROSTED_MARBLE.full().get());
                yield state(FrontierBlocks.ETERNAL_ICE.get());
            }
            case NAMELESS -> {
                if((x==0||z==0||ax==az)&&r%4==0||Math.floorMod(x*73+z*37,43)==0)
                    yield state(DecorBlocks.LUNAR_LIGHT.get());
                if(x==0||z==0||ax==az)yield state(DecorBlocks.BRONZE_TILES.full().get());
                yield state(DecorBlocks.LUNAR_BASALT.get());
            }
        };
    }
    /**
     * Public geometry contract is unchanged. This package-local pure helper
     * is also useful to catch overlapping marker/structure writes before
     * inspecting freshly generated real chunks.
     */
    static BlockState planned(SunBoss.Kind k,int x,int y,int z){
        if(y<BOTTOM||y>TOP||!footprint(x,z))return null;
        int ax=Math.abs(x),az=Math.abs(z),r=Math.max(ax,az),d=x*x+z*z;
        if(y<=34){
            if(k!=SunBoss.Kind.SKALD||r>12)return null;
            if(y==31)return state((Math.floorMod(x,6)==2&&Math.floorMod(z,6)==2)?
                DecorBlocks.GLACIAL_LIGHT.get():DecorBlocks.DEEP_BRICKS.full().get());
            return state(Blocks.WATER);
        }
        if(y==35)return floor(k,x,z);
        // Immutable functional markers, same block and coordinates as RC2-dev4.
        if(y==36){
            if(x==0&&z==12)return state(AgarthaBlocks.RUNIC_TILE.get());
            if(x==0&&z==18)return state(Blocks.LODESTONE);
            if(k==SunBoss.Kind.HELION&&((x==0&&z==-12)||(z==0&&ax==12)))
                return state(AgarthaBlocks.RUNIC_TILE.get());
            if(k==SunBoss.Kind.NAMELESS&&x==0&&z==-15)
                return state(Blocks.CHISELED_BOOKSHELF);
        }
        int ceiling=roofY(k,x,z);
        if(y>=ceiling)return y<=sealedRoofTop(k,x,z)?roof(k,x,y,z):null;
        if(shell(x,z))return wall(k,x,y,z,ceiling);

        // A common, recognisable departure portal: blue-lit full-block arch
        // and three-block-wide approach. Neither post blocks the central lane.
        if(z==18&&ax==3&&y>=36&&y<=42)
            return state(y==36||y==42?DecorBlocks.CARVED_FRIEZE.get():
                y==40?DecorBlocks.GLACIAL_LIGHT.get():DecorBlocks.DEEP_BRICKS.full().get());
        if(z==18&&y==42&&ax<=3)
            return state(ax==0?DecorBlocks.GLACIAL_LIGHT.get():DecorBlocks.DEEP_BRICKS.full().get());

        switch(k){
            case HELION -> {
                // Eight monumental columns and low outside terraces. Keep all
                // pylon access paths, the arena centre and the two axes open.
                boolean column=(ax==17&&(az==6||az==12))||(az==17&&(ax==6||ax==12));
                if(column&&y<=45){
                    if(y==36)return state(AgarthaBlocks.SOLAR_COLUMN_BASE.get());
                    if(y==44)return state(AgarthaBlocks.SOLAR_COLUMN_CAPITAL.get());
                    if(y==45)return state(DecorBlocks.SOLAR_LIGHT.get());
                    return state(AgarthaBlocks.SOLAR_COLUMN.get());
                }
                if(r>=18&&ax>=5&&az>=5&&z!=18&&y==36)
                    return state(DecorBlocks.SOLAR_MARBLE.full().get());
                // Floating sun suspended from the dome, outside every boss hitbox.
                int sphere=d+(y-51)*(y-51);
                if(y>=47&&y<=55&&sphere<=12)return state(DecorBlocks.SOLAR_LIGHT.get());
                if(y==51&&d>=25&&d<=32)return state(AgarthaBlocks.ANCIENT_BRONZE.get());
                if(d<=1&&y>=56)return state(AgarthaBlocks.ANCIENT_BRONZE.get());
                // Visible pylon spires behind the three real rune plates.
                boolean beacon=(x==0&&z==-17)||(z==0&&ax==17);
                // Keep cardinal cross lanes clear below head-height.
                if(beacon&&y>=42&&y<=48)
                    return state(y==42||y==48?DecorBlocks.SOLAR_LIGHT.get():DecorBlocks.BRONZE_PILLAR.get());
            }
            case SKALD -> {
                // Rib buttresses in side aisles, not on the ice bridge. They
                // become suspended pointed arches above the unobstructed deck.
                if(ax==17&&az>=4&&az%6==0&&y<=47){
                    if(y==36)return state(DecorBlocks.FROSTED_MARBLE.full().get());
                    if(y==44)return state(DecorBlocks.GLACIAL_LIGHT.get());
                    return state(y%3==0?AgarthaBlocks.AURORITE.get():DecorBlocks.FROSTED_MARBLE.full().get());
                }
                int ribY=48+(18-ax)*7/18;
                if(az%6==0&&ax<=17&&y==ribY)
                    return state(ax%5==0?DecorBlocks.GLACIAL_LIGHT.get():DecorBlocks.FROSTED_MARBLE.full().get());
                // Tapered ice pendants hang well above the creature/player.
                if(y>=46&&az%8==4&&(ax==12||ax==14)&&ceiling-y<=4)
                    return state(y==ceiling-4?DecorBlocks.GLACIAL_LIGHT.get():DecorBlocks.FROSTED_MARBLE.full().get());
                if(r==18&&ax>=5&&az>=5&&z!=18&&y==36)
                    return state(DecorBlocks.FROSTED_MARBLE.full().get());
            }
            case NAMELESS -> {
                // Four fractured stelae with a dark core and gilded braces.
                if((ax==17&&az==10)||(az==17&&ax==10)){
                    if(y==36||y==37)return state(DecorBlocks.LUNAR_BASALT.get());
                    if(y<=45)return state(y%3==0?DecorBlocks.LUNAR_LIGHT.get():DecorBlocks.DEEP_BRICKS.full().get());
                    if(y==46)return state(AgarthaBlocks.AURORITE.get());
                }
                // Dim luminous "constellations" suspended inside the tall vault.
                if(y>=47&&y<=54&&d>=64&&d<=100&&(ax==az||x==0||z==0))
                    return state(y==48?AgarthaBlocks.AURORITE.get():
                         y==49||y==53?DecorBlocks.LUNAR_LIGHT.get():DecorBlocks.LUNAR_BASALT.get());
                // Archive niche: unmistakeable bookshelf, open approach and a
                // separate framing arch to distinguish lore from start/exit.
                if(z==-18&&ax==3&&y<=41)
                    return state(y==40?DecorBlocks.GLACIAL_LIGHT.get():DecorBlocks.BRONZE_PILLAR.get());
                if(z==-18&&ax<=3&&y==41)
                    return state(x==0?DecorBlocks.MOON_MOSAIC.get():DecorBlocks.LUNAR_BASALT.get());
            }
        }
        return null;
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
        WorldGenLevel w=ctx.level();
        if(!w.getLevel().dimension().equals(SunArena.LEVEL))return false;
        int x0=ctx.origin().getX()&~15,z0=ctx.origin().getZ()&~15;
        BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();
        boolean any=false;
        for(var kind:SunBoss.Kind.values()){
            BlockPos center=SunArena.center(kind);
            int cx=center.getX(),cz=center.getZ();
            if(x0>cx+OUTER||x0+15<cx-OUTER||z0>cz+OUTER||z0+15<cz-OUTER)continue;
            for(int x=x0;x<x0+16;x++)for(int z=z0;z<z0+16;z++){
                int dx=x-cx,dz=z-cz;
                if(!footprint(dx,dz))continue;
                for(int y=BOTTOM;y<=TOP;y++){
                    BlockState s=planned(kind,dx,y,dz);
                    if(s!=null&&w.ensureCanWrite(pos.set(x,y,z))){
                        any|=w.setBlock(pos,s,2);
                    }
                }
            }
        }
        return any;
    }
}
