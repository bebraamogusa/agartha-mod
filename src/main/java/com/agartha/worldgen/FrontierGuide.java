package com.agartha.worldgen;

import com.agartha.teleport.AgarthaTeleport;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Wayfinding only: a heading and landmarks, never a teleport or a chunk request. */
public final class FrontierGuide {
    private FrontierGuide() {}

    public enum Destination {
        FOREST("forest",832,0),
        CAVES("caves",-752,0),
        LAKE("lake",0,-752),
        FIELDS("fields",0,832),
        ISLANDS("islands",8,1288),
        CITY("city",0,152);

        private final String key;
        private final int x,z;
        Destination(String key,int x,int z){this.key=key;this.x=x;this.z=z;}
        public String key(){return key;}
        public int x(){return x;}
        public int z(){return z;}
        public Component label(){return Component.translatable("frontier.agartha."+key);}
    }

    private static boolean inAgartha(ServerPlayer p) {
        if(p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)) return true;
        p.sendSystemMessage(Component.translatable("frontier.agartha.need_dimension"),true);
        return false;
    }

    public static int list(ServerPlayer p) {
        if(!inAgartha(p))return 0;
        p.sendSystemMessage(Component.translatable("frontier.agartha.route"),false);
        for(Destination destination:Destination.values()) {
            p.sendSystemMessage(Component.translatable("frontier.agartha.landmark",
                destination.label(),destination.x,destination.z),false);
        }
        p.sendSystemMessage(Component.translatable("frontier.agartha.island_hint"),false);
        p.sendSystemMessage(Component.translatable("frontier.agartha.return_hint"),false);
        return 1;
    }

    public static int point(ServerPlayer p,Destination destination) {
        if(!inAgartha(p))return 0;
        double dx=destination.x+.5-p.getX(),dz=destination.z+.5-p.getZ();
        double distance=Math.hypot(dx,dz);
        p.sendSystemMessage(Component.translatable("frontier.agartha.heading",
            destination.label(),destination.x,destination.z,(int)Math.round(distance)),true);
        if(destination==Destination.ISLANDS)
            p.sendSystemMessage(Component.translatable("frontier.agartha.island_hint"),false);
        if(distance>1) {
            Vec3 origin=p.position().add(0,.35,0);
            Vec3 dir=new Vec3(dx/distance,0,dz/distance);
            for(int i=1;i<=12;i++) {
                Vec3 at=origin.add(dir.scale(.45*i));
                p.level().sendParticles(p,ParticleTypes.END_ROD,false,false,at.x,at.y,at.z,1,.025,.025,.025,0);
            }
        }
        return 1;
    }
}
