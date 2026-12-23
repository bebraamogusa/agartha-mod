package com.agartha.worldgen;

import com.agartha.registry.AgarthaBlocks;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;

final class Homes {
    private Homes() {}
    private static final int Y=Citadel.FLOOR;

    static boolean column(CityPiece.Column c,int x,int z) {
        int a=Math.abs(x);
        if (a<61 || a>111 || z<109 || z>154) return false;
        int center=a<78 ? 70 : a<94 ? 86 : 102;
        int u=a-center, w=Math.abs(u), v=z<=132 ? z-118 : 146-z;
        // Only the forward, non-overlap row of new/palette-1 city pieces is modernized.
        boolean modern=c.modernPalette() && z<=124;
        var accent=center==70 ? Blocks.OXIDIZED_CUT_COPPER : center==86 ? Blocks.CUT_COPPER : Blocks.DARK_PRISMARINE;
        var timber=Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        var plank=Blocks.SPRUCE_PLANKS.defaultBlockState();
        c.set(Y, w<=1 || Math.abs(z-132)<=1 ? Citadel.BRICKS : Dawn.SNOW);
        if (w<=6 && Math.abs(v)<=6) {
            if (w<=5 && Math.abs(v)<=5) {
                c.set(Y,plank);
                boolean door=w<=1 && Math.abs(v)==5;
                boolean wall=w==5 || Math.abs(v)==5;
                if (wall) {
                    for(int h=1;h<=5;h++) {
                        if (door && h<=3) continue;
                        boolean post=w==5 && Math.abs(v)==5 || Math.abs(v)==5 && w==2;
                        boolean window=w==5 ? Math.abs(v)<=2 : w==3 || w==4;
                        c.set(Y+h,post ? timber : h==1 ? (modern ? AgarthaBlocks.MARBLE.get().defaultBlockState() : Dawn.STONE) : h==5 ? (modern ? AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState() : accent.defaultBlockState()) :
                            window && (h==2 || h==3) ? (modern ? AgarthaBlocks.POLAR_GLASS.get().defaultBlockState() : Dawn.AMBER) : plank);
                    }
                }
                if (w<=1 && v!=0 && Math.abs(v)<=4) c.set(Y+1,Blocks.BLUE_CARPET.defaultBlockState());
                if (u==-4 && (v==-3 || v==-2)) {
                    c.set(Y+1,Blocks.CYAN_BED.defaultBlockState()
                        .setValue(BedBlock.FACING,z<132 ? Direction.NORTH : Direction.SOUTH)
                        .setValue(BedBlock.PART,v==-3 ? BedPart.HEAD : BedPart.FOOT));
                }
                if (u==-4 && v>=0 && v<=3) {
                    c.set(Y+1,v==0 ? Blocks.BARREL.defaultBlockState() : v==1 ? Blocks.CRAFTING_TABLE.defaultBlockState() :
                        v==2 ? Blocks.SMOKER.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState());
                    if (v==3) c.set(Y+2,Blocks.POTTED_AZURE_BLUET.defaultBlockState());
                    if (v==0) c.set(Y+2,modern ? AgarthaBlocks.LANTERN.get().defaultBlockState() : Blocks.LANTERN.defaultBlockState());
                }
                if (u==3 && Math.abs(v)<=1) {
                    c.set(Y+1,plank);
                    if (v==0) c.set(Y+2,modern ? AgarthaBlocks.LANTERN.get().defaultBlockState() : Blocks.LANTERN.defaultBlockState());
                }
                if (w==0 && v==0) c.set(Y+5,Dawn.WARM);
                c.set(Y+6,plank);
            }
            int ridge=12-w;
            for(int h=7;h<ridge;h++) if (Math.abs(v)==5) c.set(Y+h,w==0 && h==9 ? Dawn.WARM : timber);
            c.set(Y+ridge,modern ? AgarthaBlocks.ROOF_TILES.get().defaultBlockState() : accent.defaultBlockState());
            c.set(Y+ridge+1,Dawn.SNOW);
            if (u==3 && v==-4) {
                for(int h=2;h<=12;h++) c.set(Y+h,modern ? AgarthaBlocks.BRICKS.get().defaultBlockState() : Dawn.STONE);
                c.set(Y+13,Blocks.SOUL_CAMPFIRE.defaultBlockState());
            }
            if (w==2 && Math.abs(v)==6) c.set(Y+1,Dawn.WARM);
            return true;
        }
        // Open market booths offset from the lane between facing front doors.
        int booth=Math.abs(u-5);
        if (booth<=2 && Math.abs(z-132)<=2) {
            if (booth==2 && Math.abs(z-132)==2)
                for(int h=1;h<=3;h++) c.set(Y+h,timber);
            if (z==132 && booth<=1) {
                c.set(Y+1,u==5 ? Blocks.BARREL.defaultBlockState() : plank);
                if (u==5) c.set(Y+2,Blocks.LANTERN.defaultBlockState());
            }
            c.set(Y+4,booth==1 ? Citadel.SMOOTH : accent.defaultBlockState());
        }
        return true;
    }
}
