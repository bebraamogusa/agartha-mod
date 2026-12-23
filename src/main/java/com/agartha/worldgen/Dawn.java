package com.agartha.worldgen;

import net.minecraft.world.level.block.Blocks;

final class Dawn {
    static final net.minecraft.world.level.block.state.BlockState
        SNOW=Blocks.SNOW_BLOCK.defaultBlockState(), WARM=Blocks.OCHRE_FROGLIGHT.defaultBlockState(),
        GOLD=Blocks.GOLD_BLOCK.defaultBlockState(), AMBER=Blocks.YELLOW_STAINED_GLASS.defaultBlockState(),
        STONE=Blocks.TUFF_BRICKS.defaultBlockState(), SLATE=Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final int Y=Citadel.FLOOR;
    private Dawn() {}

    static void relief(CityPiece.Column c,int x,int z) {
        int a=Math.abs(x);
        if (z!=95 || a>22) return;
        // A radiant disc, long robes and swept feathers above the observatory.
        for(int h=-11;h<=31;h++) {
            int radius=a*a+h*h;
            if(radius<=121) c.set(124+h,radius>99 ? GOLD : radius>78 ? AMBER : WARM);
            int wing=14+a*3/4;
            if(a>2 && h<=wing && h>=wing-11+a%4 && h>=9)
                c.set(124+h,h==wing || a%4==0 ? GOLD : h==wing-1 ? WARM : Citadel.SMOOTH);
            if(h>=6 && h<=19 && a<=1+(19-h)/4)
                c.set(124+h,a==0 ? WARM : GOLD);
            if(a*a+(h-21)*(h-21)<=5) c.set(124+h,WARM);
        }
    }

    static boolean street(CityPiece.Column c,int x,int z) {
        int a=Math.abs(x);
        // Side approaches at the two southern temple pairs meet the raised ice deck.
        if (a>=7 && a<=19 && (Math.abs(z-164)<=3 || Math.abs(z-207)<=3)) {
            int rise=z<180 ? Math.max(0,Causeway.deck(z)-Y-(a-7)/2) : 0;
            for(int i=0;i<=rise;i++) c.set(Y+i,i==rise ? SNOW : STONE);
            return true;
        }
        if(a>18 || z< -42 || z>72) return false;
        int u=Math.abs(a-13), v=Math.abs(z-30), r=Math.max(u,v);
        if(r<=5) {
            // Twin bell houses. West holds a tuning fork, east a lit map table.
            c.set(Y,r==4 ? GOLD : Citadel.SMOOTH);
            int roof=12+(5-r)*3;
            if (r==5 && Math.min(u,v)>=2) {
                for(int h=1;h<=12;h++) c.set(Y+h,h%6==0 ? Citadel.CHISELED :
                    Math.min(u,v)==3 && h>2 ? (h%4==0 ? WARM : AMBER) : SLATE);
            } else if (r==5) {
                for(int h=10-Math.min(u,v)*2;h<=12;h++) c.set(Y+h,STONE);
            }
            for(int h=roof-3;h<=roof;h++) c.set(Y+h,h==roof ? SNOW : h==roof-1 ? STONE : SLATE);
            if(r==0) {
                c.set(Y+1,x<0 ? Blocks.NOTE_BLOCK.defaultBlockState() : Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
                for(int h=1;h<=6;h++) c.set(Y+roof+h,h==6 ? WARM : GOLD);
            }
            if(r==2 && u==2 && v==2) c.set(Y+1,WARM);
            return true;
        }
        if(a==6 && Math.floorMod(z,12)==4) {
            for(int h=0;h<=5;h++) c.set(Y+h,h==4 ? WARM : h==5 ? SNOW : h==1 ? STONE : SLATE);
            return true;
        }
        if(a<=5) {
            c.set(Y,a==5 ? STONE : a==3 && Math.floorMod(z,6)==0 ? WARM :
                a==2 ? Citadel.PACKED : SNOW);
            return true;
        }
        return false;
    }
}
