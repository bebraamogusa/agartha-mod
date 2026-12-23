package com.agartha.worldgen;

/** Coordinate contract shared by biome selection, terrain and bounded features. */
public enum FrontierRegion {
    CITY, SILVER_FOREST, CRYSTAL_CAVES, FROZEN_LAKE, SOLAR_FIELDS, FLOATING_ISLANDS;

    private static long abs(int n) { return Math.abs((long)n); }

    public static FrontierRegion at(int x,int z) {
        long ax=abs(x),az=abs(z);
        if (Math.max(ax,az)<704) return CITY;
        if (z>=1152 && z>ax) return FLOATING_ISLANDS;
        if (ax>=az) return x>=0 ? SILVER_FOREST : CRYSTAL_CAVES;
        return z>=0 ? SOLAR_FIELDS : FROZEN_LAKE;
    }

    /** Narrow, unobstructed marked lane; the old ring itself is never flattened. */
    public static boolean isTrailLane(int x,int z) {
        long ax=abs(x),az=abs(z),r=Math.max(ax,az);
        if (r<256 || r>1536) return false;
        if (Math.abs(r-640)<=3) return true;
        if (Math.min(ax,az)>3) return false;
        if (ax>=az && x<0) return ax<=748;
        if (az>ax && z<0) return az<=760;
        return true;
    }

    public static double smooth(double t) {
        t=Math.clamp(t,0.0,1.0);
        return t*t*(3.0-2.0*t);
    }
}
