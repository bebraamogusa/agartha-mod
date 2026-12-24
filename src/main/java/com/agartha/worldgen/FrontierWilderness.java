package com.agartha.worldgen;

/**
 * Seeded, continuous wilderness climate and terrain profiles. The caller supplies
 * registered world-seeded noises; this class has no mutable world state, cache,
 * RandomSource, chunk reads, or dependence on exploration order.
 */
public final class FrontierWilderness {
    private FrontierWilderness() {}
    public static final int LEGACY_RADIUS=1024;
    private static double smooth(double t){return FrontierRegion.smooth(t);}
    private static double r(int x,int z){return Math.max(Math.abs((long)x),Math.abs((long)z));}

    private static double distance(int x,int z,int cx,int cz){
        return Math.max(Math.abs((long)x-cx),Math.abs((long)z-cz));
    }
    /** Full old terrain through the city and story frontiers; gently blend beyond.
     * Also preserve the first tether, whale coast, and RC2's verified beacon. */
    public static double influence(int x,int z) {
        double radius=r(x,z);
        if(radius<=LEGACY_RADIUS)return 0;
        double weight=smooth((radius-LEGACY_RADIUS)/384);
        double axis=Math.min(Math.abs((long)x),Math.abs((long)z));
        double road=(1-smooth((axis-32)/48))*(1-smooth((radius-1536)/72));
        double anchorA=smooth((distance(x,z,24,1288)-92)/64);
        double anchorB=smooth((distance(x,z,136,1432)-48)/64);
        return weight*(1-road)*anchorA*anchorB;
    }

    /** The only two legacy island ellipsoids deliberately retained in 1.1. */
    public static boolean fixedIsland(int ix,int iz) {
        return ix==0&&iz==0 || ix==1&&iz==1;
    }

    // Compass is only a fading prior, never the outer world's classification.
    // The pair of low-frequency registered noises gives overlapping natural
    // climate fields; the prior avoids hard step changes around protected sites.
    private static double legacyAffinity(int i,int x,int z) {
        double ax=Math.abs((long)x),az=Math.abs((long)z);
        return switch(i) {
            case 0 -> smooth((x-az+96)/192);
            case 1 -> smooth((-x-az+96)/192);
            case 2 -> smooth((-z-ax+96)/192);
            case 3 -> smooth((z-ax+96)/192)*(1-smooth((z-1080.0)/144));
            default -> smooth((z-ax+96)/192)*smooth((z-1080.0)/144);
        };
    }

    // The five sectors of a climate *value space*, not five geographic wedges.
    private static double score(int i,double a,double b,int x,int z,double w) {
        double local=switch(i) {
            case 0 -> a;
            case 1 -> -.809016994*a-.587785252*b;
            case 2 -> .309016994*a-.951056516*b;
            case 3 -> -.809016994*a+.587785252*b;
            default -> .309016994*a+.951056516*b;
        };
        // Fully wild columns have no compass prior. Keep +0.0 to preserve the
        // original signed-zero semantics, without calculating five dead affinities.
        return w==1.0 ? local+0.0 : local+(1-w)*.72*legacyAffinity(i,x,z);
    }
    private static FrontierRegion region(int i){return switch(i){
        case 0 -> FrontierRegion.SILVER_FOREST;
        case 1 -> FrontierRegion.CRYSTAL_CAVES;
        case 2 -> FrontierRegion.FROZEN_LAKE;
        case 3 -> FrontierRegion.SOLAR_FIELDS;
        default -> FrontierRegion.FLOATING_ISLANDS;
    };}
    public static FrontierRegion regionAt(int x,int z,double a,double b){
        return regionAt(x,z,a,b,influence(x,z));
    }
    static FrontierRegion regionAt(int x,int z,double a,double b,double w) {
        if(w==0)return FrontierRegion.at(x,z);
        int best=0;double top=score(0,a,b,x,z,w);
        for(int i=1;i<5;i++){
            double s=score(i,a,b,x,z,w);
            if(s>top){top=s;best=i;}
        }
        return region(best);
    }

    /**
     * Terrain equals old geometry where influence is zero. Outside, neighboring
     * climate profiles share smooth weights, so a biome boundary never imposes
     * an abrupt step in ground elevation. Relief is a separate seeded noise.
     */
    public static double terrain(int x,int z,double legacy,double a,double b,double relief,double fine) {
        return terrain(x,z,legacy,a,b,relief,fine,influence(x,z));
    }

    static double terrain(int x,int z,double legacy,double a,double b,double relief,double fine,double w) {
        if(w==0)return legacy;
        // Reuse scores rather than resampling the five compass affinities twice.
        double s0=score(0,a,b,x,z,w),s1=score(1,a,b,x,z,w),s2=score(2,a,b,x,z,w),
            s3=score(3,a,b,x,z,w),s4=score(4,a,b,x,z,w);
        double top=Math.max(Math.max(Math.max(Math.max(s0,s1),s2),s3),s4);
        double sum=0,mixed=0;
        double h=Math.clamp(relief,-1.0,1.0),d=Math.clamp(fine,-1.0,1.0);
        for(int i=0;i<5;i++){
            double s=switch(i){case 0 -> s0;case 1 -> s1;case 2 -> s2;case 3 -> s3;default -> s4;};
            double q=Math.max(0,1-(top-s)/.38);
            q*=q;
            double local=switch(i){
                case 0 -> 93+28*h+5*d; // undulating forest, low thickets and ridgelines
                case 1 -> 114+34*h+10*d; // broad crystal uplands, not a featureless wall
                case 2 -> 74+24*h+3*d; // coherent depressions can reach sea level
                case 3 -> 86+17*h+4*d; // broad rolling fields with terraces and hollows
                default -> 88+18*h+5*d; // continuous mainland beneath detached islands
            };
            mixed+=q*local;sum+=q;
        }
        double target=Math.clamp(mixed/sum,50,142);
        return legacy+(target-legacy)*w;
    }

    /**
     * A contour in an independent seeded low-frequency noise field creates
     * variable connected shapes instead of stamping ellipsoids on a lattice.
     * Altitude/thickness vary continuously. No island exists in a non-sky
     * climate or within the protected legacy tether/waystation neighborhood.
     */
    public static double islandDensity(int x,int y,int z,double a,double b,double mass,double altitude,double w) {
        if(w==0||y<154||y>231)return Double.NEGATIVE_INFINITY;
        double field=islandField(x,z,a,b,mass,w),center=islandCenter(altitude);
        return islandDensityAt(y,field,center,islandHalfThickness(mass,field,center));
    }

    static double islandField(int x,int z,double a,double b,double mass,double w) {
        if(w==0)return Double.NEGATIVE_INFINITY;
        double sky=score(4,a,b,x,z,w),other=Double.NEGATIVE_INFINITY;
        for(int i=0;i<4;i++)other=Math.max(other,score(i,a,b,x,z,w));
        double border=smooth((sky-other)/.22);
        if(border==0)return Double.NEGATIVE_INFINITY;
        double field=mass-.32-(1-border)*.27-(1-w)*.36;
        if(field<=-.5)return Double.NEGATIVE_INFINITY;
        // A climate boundary and protected-site blend are hard gates elsewhere.
        // Taper positive solid density to zero there, rather than chopping through
        // a thick island column and revealing a vertical, curtain-like edge.
        // Limit the correction to the shoulders: preserve the mass and thickness
        // of interior island columns instead of flattening whole islands.
        return field>0?field*smooth(border/.40)*smooth(w/.25):field;
    }

    static double islandCenter(double altitude) {return 191+22*Math.clamp(altitude,-1,1);}
    static double islandHalfThickness(double mass,double field,double center) {
        double half=9+11*smooth((mass-.32)/.64);
        if(field>0) {
            // Preserve a non-solid guard cell at both vertical domain bounds. The
            // original shape can otherwise be clipped by y=154 or y=231, leaving
            // broad flat cut surfaces. Scale only extrema that would cross them.
            half=Math.min(half,Math.min((center-155)/Math.sqrt(field/.82),
                (230-center)/Math.sqrt(field/1.35)));
        }
        return half;
    }

    static double islandDensityAt(int y,double field,double center,double halfThickness) {
        if(y<154||y>231||field==Double.NEGATIVE_INFINITY)return Double.NEGATIVE_INFINITY;
        double dy=(y-center)/halfThickness;
        // Steeper lower edge and a gentler upper plateau read as rock strata,
        // with silhouettes following the mass noise rather than circular disks.
        double vertical=dy<0?dy*dy*.82:dy*dy*1.35;
        return (field-vertical)*6;
    }
}
