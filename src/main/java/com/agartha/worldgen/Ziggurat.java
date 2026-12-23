package com.agartha.worldgen;

import com.agartha.worldgen.Citadel.Zig;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stepped pyramid. Tier k is a square wall ring of radius r - k*inset standing on the terrace of the
 * level below; even tiers are hollow halls and one 5x5 stair well spirals up through the odd tiers.
 */
final class Ziggurat {
    private static final BlockState STAIR = Blocks.QUARTZ_STAIRS.defaultBlockState();

    private final Zig zig;

    Ziggurat(Zig zig) {
        this.zig = zig;
    }

    boolean covers(int x, int z) {
        return Math.max(Math.abs(x - zig.cx()), Math.abs(z - zig.cz())) <= zig.r() + zig.inset();
    }

    void column(CityPiece.Column c, int x, int z) {
        int sx = x - zig.cx();
        int sz = z - zig.cz();
        int dx = Math.abs(sx);
        int dz = Math.abs(sz);
        int d = Math.max(dx, dz);
        int along = Math.min(dx, dz);
        int inset = zig.inset();
        int tierH = zig.tierH();
        int top = zig.top();
        // The entire apron belongs to this structure, including the space outside the walls.
        if (d>zig.r()) {
            c.set(Citadel.FLOOR-1,Citadel.BRICKS);
            c.set(Citadel.FLOOR,along<=3 ? Citadel.BRICKS : d==zig.r()+1 ? Citadel.CHISELED : Dawn.SNOW);
        }

        if (d <= zig.r()) {
            int tier = Math.min(zig.tiers() - 1, Math.max(0, (zig.r() - d) / inset));
            for (int level = 1; level <= tier + 1; level++) {
                int ring = zig.r() - (level - 1) * inset;
                int y0 = Citadel.FLOOR + (level - 1) * tierH;
                boolean wall = d > ring - inset;
                if (level == 1) {
                    c.set(y0, d == zig.r() ? Citadel.BLUE : wall ? Citadel.BRICKS : Citadel.SMOOTH);
                }
                for (int y = y0 + 1; y < y0 + tierH; y++) {
                    c.set(y, (level == 1 ? wall && along > 3 : wall) || (level - 1) % 2 == 1
                        ? Citadel.BRICKS : Citadel.AIR);
                }
                c.set(y0 + tierH, level == tier + 1 && d == ring ? Citadel.CHISELED : Citadel.SMOOTH);
            }
        }

        for (int level = 0; level < zig.tiers(); level += 2) {
            int y = Citadel.FLOOR + level * tierH;
            int roomR = zig.roomR(level);
            if (dx == 0 && dz == 0) {
                c.set(y + tierH - 1, Citadel.LANTERN);
            }
            if (roomR > 3 && d == roomR && (along == 0 || along * 2 >= roomR)) {
                c.set(y, Citadel.LANTERN);
            }
        }

        // Inlaid approach lanes and lit columns leave all four entrances clear.
        if (d >= 4 && d < zig.roomR(0)) {
            if (along == 2) {
                c.set(Citadel.FLOOR, d % 5 == 0 ? Citadel.LANTERN : Citadel.BLUE);
            }
            if (along == 5 && (d - 6) % 6 == 0) {
                for (int h = 0; h <= tierH; h++) {
                    c.set(Citadel.FLOOR + h, h == 2 ? Citadel.LANTERN :
                        h == 1 || h == tierH - 1 ? Citadel.CHISELED : Citadel.POLISHED_DEEPSLATE);
                }
            }
            if (d == 6 || (d > 6 && along == 5)) {
                c.set(Citadel.FLOOR + tierH, Citadel.POLISHED_DEEPSLATE);
            }
        }

        // Reading niches and hanging chandeliers flank the central aisles.
        if (tierH>=8 && d<zig.roomR(0)-2 && along>=7) {
            int y=Citadel.FLOOR;
            if (along==8 && d%6==2) {
                for(int h=1;h<=tierH;h++) c.set(y+h,h==2 || h==tierH-2 ? Dawn.WARM :
                    h==1 || h==tierH-1 ? Dawn.GOLD : Citadel.CHISELED);
            } else if (along==7 && d%6==4) {
                c.set(y+1,Blocks.CHISELED_BOOKSHELF.defaultBlockState());
                c.set(y+2,Blocks.LANTERN.defaultBlockState());
            } else if ((dx+dz)%8==0) c.set(y,Dawn.STONE);
            if (d==along && d%6==4) {
                c.set(y+tierH-1,Dawn.GOLD);
                c.set(y+tierH-2,Dawn.WARM);
                c.set(y+tierH-3,Blocks.END_ROD.defaultBlockState());
            }
        }
        // The post and its garden keep their existing layout. Upper chambers
        // alternate between workshops, a library and the observatory.
        if (tierH>=8) {
            for (int floor=0;floor<zig.tiers();floor+=2) {
                int room=zig.roomR(floor);
                if (room<9 || d>=room-1 || along<3) continue;
                int y=Citadel.FLOOR+floor*tierH;
                if (d==room-2 && along>=4) {
                    if (sz<0 && dz==d) {
                        for(int h=1;h<=4;h++) c.set(y+h,dx%5==0 ?
                            (h==3 ? Dawn.WARM : Dawn.STONE) : Blocks.BOOKSHELF.defaultBlockState());
                    } else if (along%4==0) {
                        c.set(y+1,Citadel.CHISELED);
                        c.set(y+2,Blocks.POTTED_BLUE_ORCHID.defaultBlockState());
                    }
                }
                if (d==room-3 && along==4) {
                    c.set(y+1,sz>0 ? Blocks.LECTERN.defaultBlockState() : Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
                }
                if (floor>0 && d==6 && along>=3) {
                    c.set(y+1,sx<0 ? Blocks.BOOKSHELF.defaultBlockState() :
                        sz<0 ? Blocks.LOOM.defaultBlockState() : Blocks.SMITHING_TABLE.defaultBlockState());
                    if (along==4) c.set(y+2,Blocks.LANTERN.defaultBlockState());
                }
                if (floor==0 && room>=14 && sx<0 && dx>=8 && dx<=11 && dz%5==3 && dz<room-3) {
                    c.set(y+1,Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,
                        sz<0 ? Direction.NORTH : Direction.SOUTH));
                }
                if (floor==0 && room>=14 && sx>0 && dx>=8 && dx<=11 && sz<0 && dz==9) {
                    c.set(y+1,dx==8 ? Blocks.BREWING_STAND.defaultBlockState() :
                        dx==9 ? Blocks.CAULDRON.defaultBlockState() :
                        dx==10 ? Blocks.CRAFTING_TABLE.defaultBlockState() : Blocks.BARREL.defaultBlockState());
                }
                if (along==3 && d<room-3) c.set(y,zig.cx()<0 ? Blocks.DARK_PRISMARINE.defaultBlockState() :
                    Blocks.CUT_COPPER.defaultBlockState());
            }
            if (zig.cz()==40 && sx>=6 && sx<=10 && sz>=6 && sz<=10) {
                int r=Math.max(Math.abs(sx-8),Math.abs(sz-8));
                c.set(Citadel.FLOOR,r==0 ? Dawn.GOLD : r==1 ? Dawn.SLATE : Citadel.CHISELED);
                if (r==0) {
                    for(int h=1;h<tierH;h++) c.set(Citadel.FLOOR+h,h==1 ? Citadel.LANTERN :
                        h==tierH-1 ? Dawn.GOLD : Citadel.AIR);
                } else if (Math.abs(sx-8)==2 && Math.abs(sz-8)==2) {
                    c.set(Citadel.FLOOR+1,Dawn.STONE);
                    c.set(Citadel.FLOOR+2,Blocks.AMETHYST_CLUSTER.defaultBlockState());
                }
            }
        }
        // A stepped masonry skin. The original stairwell and habitable floors remain inside.
        if (d>=4 && d<=zig.r()) {
            int k=Math.min(zig.tiers()-1,(zig.r()-d)/inset);
            int shelf=zig.r()-k*inset-d;
            int base=Citadel.FLOOR+k*tierH;
            int cap=base+tierH;
            if (shelf==0) {
                int bay=(along+3*(k%2))%7;
                for (int h=1;h<=tierH;h++) {
                    if (k==0 && along<=3 && h<tierH) continue;
                    boolean slit=(bay==3 || bay==4) && h>=2 && h<tierH-1;
                    var material=h==tierH ? Citadel.CHISELED : h==1 ? Citadel.POLISHED_DEEPSLATE :
                        slit ? (h==2 || h==tierH-2 ? Dawn.WARM : Dawn.AMBER) :
                        bay==0 || bay==6 ? Dawn.SLATE : Dawn.STONE;
                    if (k>0 && Math.abs(along-5)+Math.abs(h-tierH/2)==3) material=Dawn.GOLD;
                    c.set(base+h,material);
                }
            }
            if (k<zig.tiers()-1 && shelf>0) c.set(cap+1,Dawn.SNOW);
            if (shelf==0 && k>0) c.set(cap+1,Blocks.SNOW.defaultBlockState());
        }
        // Deep pointed openings. A gold rosette is visible above each recessed arch.
        int depth=d-zig.r();
        if (depth>=0 && depth<=inset && along<=7) {
            int vault=tierH+6-2*Math.min(5,along);
            int height=tierH+11-along-(depth==inset ? 2 : 0);
            for (int h=1;h<=height;h++) {
                if (along<=3 && h<tierH) continue;
                if (depth>0 && along<=4 && h<vault) continue;
                int rose=along*along+(h-tierH-3)*(h-tierH-3);
                c.set(Citadel.FLOOR+h,h==height ? Dawn.SNOW :
                    depth==0 && rose<=5 ? (rose<=2 ? Dawn.WARM : Dawn.GOLD) :
                    h==vault || h==vault+2 ? Citadel.CHISELED :
                    along==6 && h%5==2 ? Dawn.WARM :
                    depth%2==0 ? Dawn.SLATE : Dawn.STONE);
            }
        }
        // Paired tapering pinnacles with cornices and luminous belfries.
        int corner=Math.max(Math.abs(dx-zig.r()),Math.abs(dz-zig.r()));
        if (corner<=2 && zig.tierH()>=8) {
            int height=zig.tiers()*tierH/3;
            for (int h=1;h<=height+10;h++) {
                int radius=h<=height ? 2 : h<=height+6 ? 1 : 0;
                if (corner>radius) continue;
                c.set(Citadel.FLOOR+h,h==height+10 || h==height-1 ? Dawn.WARM :
                    h==height || h==height+6 ? Dawn.SNOW :
                    h%6==0 ? Citadel.CHISELED :
                    dx==zig.r() || dz==zig.r() ? Dawn.STONE : Dawn.SLATE);
            }
        }

        Stairs.build(c,zig,sx,sz);
        if (dx > 0 || dz > 1) {
            return;
        }
        for (int y = top + 1; y <= top + zig.spireH(); y++) {
            int row = y - top - 1;
            if (dz != 0 && row >= 2) {
                continue;
            }
            c.set(y, row == zig.spireH() - 1 ? Citadel.LANTERN
                : dz == 0 ? Citadel.PACKED : Citadel.GLASS);
        }
    }
}


