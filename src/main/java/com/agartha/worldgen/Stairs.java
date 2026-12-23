package com.agartha.worldgen;

import com.agartha.worldgen.Citadel.Zig;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;

final class Stairs {
    private Stairs() {}
    static void build(CityPiece.Column c,Zig zig,int x,int z) {
        int h=zig.tierH(), south=h/2, north=south-h+1;
        if (Math.abs(x)>2 || z<north-2 || z>south+2) return;
        int floors=0;
        while (2*(floors+1)<zig.tiers() && zig.roomR(2*(floors+1))>=south+2) floors++;
        if (floors==0) return;
        int y=Citadel.FLOOR;
        for(int i=1;i<=floors*2*h+3;i++) c.set(y+i,Citadel.AIR);
        for(int f=0;f<=floors;f++) {
            int base=y+f*2*h;
            if(z>south || f==floors && (x<=0 || z<=south-4)) c.set(base,Citadel.SMOOTH);
            if(f==floors) break;
            if(z>south) continue;
            if(z<north) {
                c.set(base+h-1,Citadel.BRICKS);
                c.set(base+h,x==0 ? Dawn.WARM : Citadel.CHISELED);
                continue;
            }
            if(x==0) {
                for(int i=1;i<=2*h;i++) c.set(base+i,i%h==2 && z==south ? Dawn.WARM :
                    z==south || z==north ? Citadel.CHISELED : Dawn.STONE);
                continue;
            }
            int rise=x<0 ? south-z+1 : h+z-north+1;
            c.set(base+rise-1,Citadel.BRICKS);
            c.set(base+rise,Blocks.QUARTZ_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING,x<0 ? Direction.NORTH : Direction.SOUTH));
        }
    }
}
