package com.agartha.worldgen;

import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

final class WinterQuarter {
    private static final int Y = Citadel.FLOOR;
    private static final net.minecraft.world.level.block.state.BlockState SNOW = Blocks.SNOW_BLOCK.defaultBlockState();
    private WinterQuarter() {}

    // Stay out of the two structure-reference overlap rows (chunk z = +/-8).
    static void settle(WorldGenLevel level, BoundingBox clip) {
        Resident.settle(level,clip, 3,116,Resident.GUIDE);
        Resident.settle(level,clip,-3,72,Resident.GUIDE);
        Resident.settle(level,clip,-40,106,Resident.HEALER);
        Resident.settle(level,clip,-44,108,Resident.GUIDE);
        Resident.settle(level,clip,40,106,Resident.SEER);
        Resident.settle(level,clip,44,108,Resident.GUIDE);
        Resident.settle(level,clip,-3,28,Resident.HEALER);
        Resident.settle(level,clip,3,-12,Resident.SEER);
        Resident.settle(level,clip,-3,-34,Resident.GUIDE);
        Resident.settle(level,clip,3,-63,Resident.SEER);
        Resident.settle(level,clip,-13,32,Resident.GUIDE);
        Resident.settle(level,clip,13,32,Resident.SEER);
        Resident.settle(level,clip,-31,164,Resident.HEALER);
        Resident.settle(level,clip,31,164,Resident.GUIDE);
        Resident.settle(level,clip,-39,207,Resident.SEER);
        Resident.settle(level,clip,39,207,Resident.HEALER);
        Resident.settle(level,clip,-45,40,Resident.HEALER);
        Resident.settle(level,clip,45,40,Resident.GUIDE);
        Resident.settle(level,clip,-2,49,Resident.GUIDE);
        Resident.settle(level,clip,0,49,Resident.SEER);
        Resident.settle(level,clip,2,49,Resident.HEALER);
        Resident.settle(level,clip,70,118,Resident.GUIDE);
        Resident.settle(level,clip,70,146,Resident.HEALER);
        Resident.settle(level,clip,86,118,Resident.SEER);
        Resident.settle(level,clip,86,146,Resident.GUIDE);
        Resident.settle(level,clip,102,118,Resident.HEALER);
        Resident.settle(level,clip,102,146,Resident.SEER);
        Resident.settle(level,clip,-70,118,Resident.HEALER);
        Resident.settle(level,clip,-70,146,Resident.SEER);
        Resident.settle(level,clip,-86,118,Resident.GUIDE);
        Resident.settle(level,clip,-86,146,Resident.HEALER);
        Resident.settle(level,clip,-102,118,Resident.SEER);
        Resident.settle(level,clip,-102,146,Resident.GUIDE);
    }

    static void landscape(CityPiece.Column c,int x,int z) {
        int a = Math.abs(x);
        // Keep all streets through temple doors level.
        boolean street = a<=4 && z>=-136 && z<=118
            || a<=90 && (Math.abs(z-95)<=3 || Math.abs(z-40)<=3
            || Math.abs(z+56)<=3 || Math.abs(z+90)<=3 || Math.abs(z-78)<=3)
            || a<=108 && Math.abs(z-106)<=3
            || a>=60 && a<=108 && z>=155 && z<=159
            || Math.abs(a-59)<=1 && z>=106 && z<=159
            || (Math.abs(a-48)<=3 || Math.abs(a-86)<=3) && z>=-90 && z<=106;
        if (street) {
            c.set(Y, a==0 || a==4 ? Citadel.BLUE : Citadel.BRICKS);
            return;
        }
        // Frozen reflecting pools flanking the processional avenue.
        double lake = Math.pow((a-24)/14.0,2)+Math.pow((z+15)/17.0,2);
        if (lake <= 1) {
            if((x+z)%11==0)c.set(Y-1,Citadel.LANTERN);
            else c.setNatural(Y-1,Citadel.BLUE);
            c.setNatural(Y, lake>.86 ? SNOW : Citadel.PACKED);
            return;
        }
        double wave = Math.sin(x*.17+z*.09)+Math.cos(z*.13-x*.07)+Math.sin((x-z)*.054);
        double height = Math.min(1, (a-4)/18.0) * (1.1 + wave*.65);
        if (z>120 && a>14) {
            double rim = Math.min(1,(a-14)/32.0) * Math.min(1,(z-120)/36.0)
                * Math.min(1,(124-a)/16.0) * Math.min(1,(240-z)/24.0);
            height += rim*(9+wave*3);
        }
        int h = Math.max(0,(int)Math.floor(height));
        for (int i=0;i<=h;i++) c.setNatural(Y+i,i<h-1 ? Citadel.PACKED : SNOW);
        if (wave>.15) c.set(Y+h+1,Blocks.SNOW.defaultBlockState());
    }

    static boolean pavilion(CityPiece.Column c, int x, int z) {
        int u = Math.abs(x)-42, v = z-106;
        int a = Math.abs(u), b = Math.abs(v);
        if (a>10 || b>10 || a+b>15) return false;
        int r = Math.max(Math.max(a,b),a+b-5);
        var accent = x<0 ? Blocks.PRISMARINE_BRICKS.defaultBlockState() : Blocks.AMETHYST_BLOCK.defaultBlockState();
        c.set(Y,r==7 ? accent : r==0 ? Citadel.LANTERN : Citadel.SMOOTH);
        for (int i=1;i<=6;i++) c.set(Y+i,Citadel.AIR);
        if (r==10 && Math.min(a,b)>2) {
            for (int i=1;i<=6;i++) c.set(Y+i,i==1 || i==6 ? accent :
                Math.min(a,b)==4 ? Citadel.BRICKS : Citadel.GLASS);
        }
        if (a==6 && b==6) {
            for (int i=1;i<=6;i++) c.set(Y+i,i==3 ? Citadel.LANTERN : Citadel.CHISELED);
        }
        if (r==4 && a==b) {
            c.set(Y+1,accent);
            c.set(Y+2,x<0 ? Blocks.POTTED_AZURE_BLUET.defaultBlockState() : Blocks.AMETHYST_CLUSTER.defaultBlockState());
        }
        int roof=6+(int)Math.round(Math.sqrt(100-r*r)*.75);
        int next= Math.min(10,r+1);
        int edge=6+(int)Math.round(Math.sqrt(100-next*next)*.75);
        for(int i=edge;i<roof;i++) c.set(Y+i, Citadel.BRICKS);
        c.set(Y+roof, r%3==0 ? accent : a==0 || b==0 ? Citadel.GLASS : Citadel.BRICKS);
        if (a!=0 && b!=0) c.set(Y+roof+1,SNOW);
        if (r==0) {
            for(int i=1;i<=4;i++) c.set(Y+roof+i,i==4 ? Citadel.LANTERN : accent);
        }
        return true;
    }
}
