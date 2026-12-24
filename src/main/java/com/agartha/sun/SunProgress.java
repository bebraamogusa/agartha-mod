package com.agartha.sun;

import com.agartha.lower.LowerQuest;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Independent late-game advancement gates; old quest/return data is never rewritten. */
public final class SunProgress {
    private SunProgress(){}
    public static final String ECLIPSE="sun/eclipse", HEART="sun/heart", FANG="sun/ice_serpent",
        LAST_GUARDIAN="sun/last_guardian", PRICE="sun/price";
    public static boolean done(ServerPlayer p,String id){
        var a=p.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("agartha",id));
        return a!=null&&p.getAdvancements().getOrStartProgress(a).isDone();
    }
    private static boolean mark(ServerPlayer p,String id){
        var a=p.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("agartha",id));
        return a!=null&&p.getAdvancements().award(a,"complete");
    }
    public static boolean lowerComplete(ServerPlayer p){return LowerQuest.allComplete(p);}
    public static boolean canFight(ServerPlayer p,SunBoss.Kind k){
        if(!lowerComplete(p)||!done(p,ECLIPSE))return false;
        return k!=SunBoss.Kind.NAMELESS||done(p,HEART)&&done(p,FANG);
    }
    public static boolean ready(ServerPlayer p,SunBoss.Kind k){
        return p.level().getServer().overworld().getGameTime()>=p.getPersistentData().getLongOr(cooldownKey(k),0);
    }
    /** Display only. The existing ready() comparison is authoritative; never write the saved timer here. */
    static long rematchWaitSeconds(ServerPlayer p,SunBoss.Kind k){
        long now=p.level().getServer().overworld().getGameTime();
        long deadline=p.getPersistentData().getLongOr(cooldownKey(k),0);
        if(deadline<=now)return 0;
        long left=deadline-now;
        return left>0?1+(left-1)/20:Long.MAX_VALUE/20; // ceil to seconds, overflow-safe presentation
    }
    private static String cooldownKey(SunBoss.Kind k){return "sun_rematch_"+k.name().toLowerCase(java.util.Locale.ROOT);}
    static void eclipseDefended(ServerPlayer p){
        if(lowerComplete(p)&&mark(p,ECLIPSE)){
            p.sendSystemMessage(Component.translatable("sun.agartha.eclipse_won"),false);
            p.sendSystemMessage(Component.translatable("sun.agartha.helion_hint"),false);
            p.sendSystemMessage(Component.translatable("sun.agartha.skald_hint"),false);
        }
    }
    static void victory(ServerPlayer p,SunBoss.Kind k){
        if(!canFight(p,k))return;
        String id=switch(k){case HELION->HEART;case SKALD->FANG;case NAMELESS->LAST_GUARDIAN;};
        if(p.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("agartha",id))==null)return;
        boolean first=mark(p,id);
        int n=first?(k==SunBoss.Kind.HELION?3:5):1;
        give(p,new ItemStack(SunRegistries.reward(k),n));
        p.getPersistentData().putLong(cooldownKey(k),p.level().getServer().overworld().getGameTime()+1200);
        p.sendSystemMessage(Component.translatable("sun.agartha.victory",Component.translatable("entity.agartha."+k.name().toLowerCase(java.util.Locale.ROOT)),n),false);
        if(k==SunBoss.Kind.NAMELESS&&!done(p,PRICE))p.sendSystemMessage(Component.translatable("sun.agartha.archive_hint"),false);
        else if(first&&done(p,HEART)&&done(p,FANG))p.sendSystemMessage(Component.translatable("sun.agartha.nameless_hint"),false);
    }
    static void give(ServerPlayer p,ItemStack stack){
        p.getInventory().add(stack);
        if(!stack.isEmpty())p.drop(stack,false);
    }
    static boolean readPrice(ServerPlayer p){
        if(!lowerComplete(p)||!done(p,ECLIPSE)||!done(p,HEART)||!done(p,FANG)||!done(p,LAST_GUARDIAN))return false;
        mark(p,PRICE);
        p.sendSystemMessage(Component.translatable("sun.agartha.truth1"),false);
        p.sendSystemMessage(Component.translatable("sun.agartha.truth2"),false);
        return true;
    }
}
