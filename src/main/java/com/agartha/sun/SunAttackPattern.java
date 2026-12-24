package com.agartha.sun;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** Deterministic horizontal hit geometry and matching visible telegraph boundaries. No world writes or RNG. */
public final class SunAttackPattern {
    private SunAttackPattern(){}
    public record Cue(Vec3 at,Vec3 tangent,boolean safe){}
    private record Axis(double ux,double uz){
        double along(Vec3 origin,Vec3 p){return (p.x-origin.x)*ux+(p.z-origin.z)*uz;}
        double across(Vec3 origin,Vec3 p){return -(p.x-origin.x)*uz+(p.z-origin.z)*ux;}
        Vec3 at(Vec3 origin,double a,double b){return new Vec3(origin.x+a*ux-b*uz,SunArena.Y+.22,origin.z+a*uz+b*ux);}
        Vec3 tangent(){return new Vec3(ux,0,uz);}
        Vec3 normal(){return new Vec3(-uz,0,ux);}
    }
    private static Vec3 floor(Vec3 p){return new Vec3(p.x,SunArena.Y+.22,p.z);}
    private static Vec3 center(SunBoss.Kind kind){return floor(SunArena.center(kind).getBottomCenter());}
    private static Axis direction(Vec3 a,Vec3 b){
        double dx=b.x-a.x,dz=b.z-a.z,n=Math.hypot(dx,dz);
        return n<.01?new Axis(0,1):new Axis(dx/n,dz/n);
    }
    private static Axis angle(double a){return new Axis(Math.cos(a),Math.sin(a));}
    private static double distance(Vec3 a,Vec3 b){return Math.hypot(a.x-b.x,a.z-b.z);}
    private static boolean band(double d,double inner,double outer){return d>=inner&&d<=outer;}
    private static Axis cross(int sequence){return angle((sequence&1)==0?0:Math.PI/4);}
    private static Axis wallAxis(int sequence){return (sequence&1)==0?new Axis(1,0):new Axis(0,1);}
    private static double wallCoordinate(SunBoss.Kind kind,Vec3 strike,int sequence,int stage){
        double locked=wallAxis(sequence).along(center(kind),strike);
        double sign=(sequence&2)==0?1:-1;
        double base=sign>0?Math.clamp(locked-5,-14,4):Math.clamp(locked+5,-4,14);
        return base+sign*5*Math.clamp(stage,0,2);
    }
    private static Axis eclipseAxis(SunBoss.Kind kind,Vec3 strike,int stage){
        var c=center(kind);
        // First safe cross is the nearest diagonal/cardinal axis to the locked target, so the first dodge is reachable.
        double base=Math.rint(Math.atan2(strike.z-c.z,strike.x-c.x)/(Math.PI/4))*(Math.PI/4);
        return angle(base+Math.clamp(stage,0,1)*Math.PI/4);
    }
    private static double[] flare(int stage){return switch(Math.clamp(stage,0,2)){
        case 0->new double[]{2,6};case 1->new double[]{6.5,10.5};default->new double[]{11,15.2};};}
    public static int stages(SunBoss.Attack a){return switch(a){case HELION_FLARE,SKALD_ICE_WALL->3;case NAMELESS_ECLIPSE->2;default->1;};}
    public static int warningTicks(SunBoss.Attack a,int phase,int stage){
        int base=switch(a){case RAY->36;case RING->36;case SLAM->34;case BURROW->40;case BLIZZARD->38;
            case MIRROR->35;case NULL_FIELD->38;case HELION_SOLAR_CROSS->40;
            case HELION_FLARE->stage==0?40:32;case SKALD_ICE_WALL->stage==0?40:30;
            case SKALD_FROST_WAKE->42;case NAMELESS_ECLIPSE->stage==0?48:46;case NAMELESS_SCYTHE->42;
            default->34;};
        return Math.max(26,base-(Math.clamp(phase,1,3)-1)*2);
    }
    public static int recoveryTicks(SunBoss.Attack a,int phase){
        // Compound attacks already spend longer casting; offer a recognizable counterattack window afterward.
        return (stages(a)>1?38:34)-(Math.clamp(phase,1,3)-1)*3;
    }
    public static Vec3 impactCenter(SunBoss.Kind kind,SunBoss.Attack a,Vec3 origin,Vec3 strike,int sequence,int stage){
        Axis facing=direction(origin,strike);
        var c=center(kind);
        return switch(a){
            case RAY,NAMELESS_SCYTHE->facing.at(origin,Math.min(distance(origin,strike),a==SunBoss.Attack.RAY?19:15),0);
            case RING->facing.at(origin,6.45,0);
            case HELION_FLARE->{var f=flare(stage);yield direction(c,strike).at(c,(f[0]+f[1])*.5,0);}
            case NAMELESS_ECLIPSE->eclipseAxis(kind,strike,stage).at(c,7,7);
            case SKALD_ICE_WALL->wallAxis(sequence).at(c,wallCoordinate(kind,strike,sequence,stage),0);
            case SKALD_FROST_WAKE->facing.at(origin,Math.clamp(facing.along(origin,strike),1,19),0);
            default->floor(strike);};
    }
    public static boolean hits(SunBoss.Kind kind,SunBoss.Attack a,int stage,Vec3 origin,Vec3 strike,int sequence,Vec3 p){
        if(!SunArena.inside(kind,p))return false;
        double r=distance(strike,p);
        return switch(a){
            case RAY->SunBoss.rayHits(origin,strike,p);
            case RING->band(distance(origin,p),4.5,8.4);
            case SLAM->r<=4.4;case BURROW->r<=3.6;case BLIZZARD->r<=6;case MIRROR->r<=4;case NULL_FIELD->r<=5;
            case HELION_SOLAR_CROSS->{Axis d=cross(sequence);yield Math.abs(d.along(strike,p))<=1.65||Math.abs(d.across(strike,p))<=1.65;}
            case HELION_FLARE->{var f=flare(stage);yield band(distance(center(kind),p),f[0],f[1]);}
            case SKALD_ICE_WALL->{Axis d=wallAxis(sequence);yield Math.abs(d.along(center(kind),p)-wallCoordinate(kind,strike,sequence,stage))<=2.1;}
            case SKALD_FROST_WAKE->{Axis d=direction(origin,strike);double a1=d.along(origin,p),b=d.across(origin,p);
                double focus=Math.clamp(d.along(origin,strike),1,19);double spread=.34*(a1-focus);
                yield a1>=0&&a1<=20&&(Math.abs(b-spread)<=1.4||Math.abs(b+spread)<=1.4);}
            case NAMELESS_ECLIPSE->{var c=center(kind);Axis d=eclipseAxis(kind,strike,stage);double radius=distance(c,p);
                yield radius>2.7&&radius<=19.5&&Math.abs(d.along(c,p))>2.7&&Math.abs(d.across(c,p))>2.7;}
            case NAMELESS_SCYTHE->{Axis d=direction(origin,strike);double along=d.along(origin,p),across=d.across(origin,p);
                yield distance(origin,p)<=16&&(distance(origin,p)<=1.1||along>=0&&Math.abs(across)<=along*Math.tan(Math.PI*42/180));}
            default->false;
        };
    }
    private static void point(List<Cue> points,SunBoss.Kind kind,Vec3 p,Vec3 tangent,boolean safe){
        if(SunArena.inside(kind,p))points.add(new Cue(p,tangent,safe));
    }
    private static void ring(List<Cue> points,SunBoss.Kind kind,Vec3 c,double r,int n,boolean safe){
        for(int i=0;i<n;i++){
            double a=2*Math.PI*i/n;var p=new Vec3(c.x+Math.cos(a)*r,SunArena.Y+.22,c.z+Math.sin(a)*r);
            point(points,kind,p,new Vec3(-Math.sin(a),0,Math.cos(a)),safe);
        }
    }
    private static void line(List<Cue> points,SunBoss.Kind kind,Axis d,Vec3 c,double a1,double b1,double a2,double b2,int n,boolean safe){
        Vec3 tangent=d.at(c,a2,b2).subtract(d.at(c,a1,b1)).normalize();
        for(int i=0;i<=n;i++){double f=(double)i/n;point(points,kind,d.at(c,a1+(a2-a1)*f,b1+(b2-b1)*f),tangent,safe);}
    }
    public static List<Cue> warning(SunBoss.Kind kind,SunBoss.Attack a,int stage,Vec3 origin,Vec3 strike,int sequence){
        List<Cue> points=new ArrayList<>(96);
        switch(a){
            case RAY->{if(distance(origin,strike)<.01)ring(points,kind,origin,2,16,false);
                else {Axis d=direction(origin,strike);for(double side:new double[]{-1.35,1.35})line(points,kind,d,origin,0,side,20,side,13,false);}}
            case RING->{ring(points,kind,origin,4.5,14,false);ring(points,kind,origin,8.4,22,false);}
            case SLAM->ring(points,kind,strike,4.4,24,false);
            case BURROW->ring(points,kind,strike,3.6,22,false);
            case BLIZZARD->ring(points,kind,strike,6,26,false);
            case MIRROR->ring(points,kind,strike,4,22,false);
            case NULL_FIELD->ring(points,kind,strike,5,24,false);
            case HELION_SOLAR_CROSS->{Axis d=cross(sequence);for(double side:new double[]{-1.65,1.65}){
                line(points,kind,d,strike,-30,side,30,side,30,false);line(points,kind,d,strike,side,-30,side,30,30,false);}}
            case HELION_FLARE->{var f=flare(stage);ring(points,kind,center(kind),f[0],f[0]<6?16:24,false);ring(points,kind,center(kind),f[1],24,false);}
            case SKALD_ICE_WALL->{Axis d=wallAxis(sequence);var c=center(kind);double wall=wallCoordinate(kind,strike,sequence,stage);
                for(double side:new double[]{-2.1,2.1})line(points,kind,d,c,wall+side,-19,wall+side,19,20,false);}
            case SKALD_FROST_WAKE->{Axis d=direction(origin,strike);double focus=Math.clamp(d.along(origin,strike),1,19);
                for(double sign:new double[]{-1,1})for(double edge:new double[]{-1.4,1.4})
                    line(points,kind,d,origin,0,-sign*.34*focus+edge,20,sign*.34*(20-focus)+edge,16,false);}
            case NAMELESS_ECLIPSE->{var c=center(kind);Axis d=eclipseAxis(kind,strike,stage);
                // Safe lane outlines are physically distinct from danger marks, not only a HUD message.
                for(double t:new double[]{-2.7,2.7}){line(points,kind,d,c,-19,t,19,t,22,true);line(points,kind,d,c,t,-19,t,19,22,true);}
                ring(points,kind,c,2.7,12,true);ring(points,kind,c,19.5,28,true);
                for(int x=-15;x<=15;x+=5)for(int z=-15;z<=15;z+=5){var p=new Vec3(c.x+x,SunArena.Y+.22,c.z+z);
                    if(hits(kind,a,stage,origin,strike,sequence,p))point(points,kind,p,d.tangent(),false);}}
            case NAMELESS_SCYTHE->{Axis d=direction(origin,strike);double angle=Math.PI*42/180;
                for(double s:new double[]{-1,1})line(points,kind,d,origin,0,0,16*Math.cos(angle),s*16*Math.sin(angle),14,false);
                for(int i=0;i<=16;i++){double theta=-angle+2*angle*i/16;
                    point(points,kind,d.at(origin,16*Math.cos(theta),16*Math.sin(theta)),d.at(origin,-Math.sin(theta),Math.cos(theta)).subtract(floor(origin)),false);}}
            default->{}
        }
        // A shared cap independent of dimension/chunk size. Preserve representative points across every boundary.
        if(points.size()>48){
            ArrayList<Cue> selected=new ArrayList<>(48);
            for(int i=0;i<48;i++)selected.add(points.get((i*points.size())/48));
            return List.copyOf(selected);
        }
        return List.copyOf(points);
    }
}
