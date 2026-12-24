package com.agartha.client;

import com.agartha.Agartha;
import com.agartha.teleport.AgarthaTeleport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Client-only, dimension-scoped weather decoration. Server remains sole event authority. */
@EventBusSubscriber(modid=Agartha.MODID,value=Dist.CLIENT)
public final class SunEventVisual {
    private static int target,current;
    private static float blend;
    private SunEventVisual() {}
    public static void accept(int state,int remaining,int next,int delay) {
        Minecraft client=Minecraft.getInstance();
        client.execute(()->target=Mth.clamp(state,0,5));
    }
    private static boolean upper(){
        Minecraft client=Minecraft.getInstance();
        return client.level!=null&&client.level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL);
    }
    public static int state(){return upper()?current:0;}
    public static float blend(){return upper()?blend:0F;}
    public static void reset(){target=current=0;blend=0F;}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!upper()){reset();return;}
        if(current!=target){
            blend=Math.max(0F,blend-.04F);
            if(blend<=0F)current=target;
        }else blend=Math.min(current==0?0F:1F,blend+.035F);
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){reset();}
    @SubscribeEvent public static void fog(ViewportEvent.RenderFog event){
        if(state()!=2||event.getType()!=FogType.ATMOSPHERIC||!(event.getEnvironment() instanceof AtmosphericFogEnvironment))return;
        float b=blend();
        float near=event.getNearPlaneDistance(),far=event.getFarPlaneDistance();
        float end=Mth.lerp(b,far,Math.min(far,92F));
        float start=Math.min(end-.25F,Mth.lerp(b,near,Math.min(near,18F)));
        event.setNearPlaneDistance(start);event.setFarPlaneDistance(end);
    }
    @SubscribeEvent public static void fogColor(ViewportEvent.ComputeFogColor event){
        if(!upper()||event.getCamera().getFluidInCamera()!=FogType.NONE)return;
        if(event.getCamera().entity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS)||living.hasEffect(MobEffects.DARKNESS)))return;
        float b=blend();
        if(state()==2){
            event.setRed(Mth.lerp(b*.40F,event.getRed(),.40F));
            event.setGreen(Mth.lerp(b*.40F,event.getGreen(),.48F));
            event.setBlue(Mth.lerp(b*.40F,event.getBlue(),.61F));
        }else if(state()==5){
            event.setRed(event.getRed()*(1F-.45F*b));
            event.setGreen(event.getGreen()*(1F-.43F*b));
            event.setBlue(event.getBlue()*(1F-.35F*b));
        }
    }
}
