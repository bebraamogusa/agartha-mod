package com.agartha.worldgen;

import com.agartha.teleport.AgarthaTeleport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public record QuestState(int bits,boolean open) implements CustomPacketPayload {
    public static final Type<QuestState> TYPE=new Type<>(Identifier.fromNamespaceAndPath("agartha","quest_state"));
    public static final StreamCodec<FriendlyByteBuf,QuestState> CODEC=CustomPacketPayload.codec(
        (p,b)->{b.writeVarInt(p.bits);b.writeBoolean(p.open);},b->new QuestState(b.readVarInt(),b.readBoolean()));
    @Override public Type<QuestState> type(){return TYPE;}
    public static final String[] KEYS={"trade","east","west","gift","arrival","gate","garden","rim","west","east","crown"};
    public static final BlockPos[] TARGETS={
        new BlockPos(3,89,116),new BlockPos(56,89,48),new BlockPos(-40,89,48),
        new BlockPos(-40,89,106),new BlockPos(-3,93,156),new BlockPos(5,93,135),
        new BlockPos(8,90,96),new BlockPos(-5,90,220),new BlockPos(-13,89,30),
        new BlockPos(13,89,30),new BlockPos(5,93,148)};
    private static final Identifier[] STAGES={
        Identifier.fromNamespaceAndPath("agartha","hearth/market"),
        Identifier.fromNamespaceAndPath("agartha","hearth/lamps"),
        Identifier.fromNamespaceAndPath("agartha","hearth/feast"),
        Identifier.fromNamespaceAndPath("agartha","archive/signals"),
        Identifier.fromNamespaceAndPath("agartha","hearth/beacons")};
    private static final int[] FIRST={0,1,3,4,8,11};
    public static final int COMPLETE=(1<<11)-1;
    public int next(){return Integer.numberOfTrailingZeros(~bits);}
    /** Within the current chapter select a reachable next task; the beacon still requires both towers. */
    public static int localStep(int bits,BlockPos from){
        int n=Math.min(11,Integer.numberOfTrailingZeros(~bits));
        int end=n>=1&&n<=2?3:n>=4&&n<=7?8:n>=8&&n<=9?10:n+1;
        if(n==11||end==n+1)return n;
        int best=n;
        for(int i=n+1;i<end;i++)if((bits&(1<<i))==0&&TARGETS[i].distSqr(from)<TARGETS[best].distSqr(from))best=i;
        return best;
    }
    static int progress(ServerPlayer p) {
        int bits=0;
        var advancements=p.level().getServer().getAdvancements();var book=p.getAdvancements();
        for(int i=0;i<STAGES.length;i++){
            var entry=advancements.get(STAGES[i]);
            if(entry==null) continue;
            var state=book.getOrStartProgress(entry);
            for(int j=FIRST[i];j<FIRST[i+1];j++) {
                var criterion=state.getCriterion(KEYS[j]);
                if(criterion!=null && criterion.isDone()) bits|=1<<j;
            }
        }
        return bits;
    }
    private record Sent(java.lang.ref.WeakReference<ServerPlayer> player,int bits,int tick){}
    private static final java.util.Map<ServerPlayer,Sent> sent=new java.util.WeakHashMap<>();
    static void send(ServerPlayer p,boolean open) {
        if(p.connection.isAcceptingMessages() && p.connection.hasChannel(TYPE)){
            int bits=progress(p);
            Sent previous=sent.get(p);
            // A respawned player may reuse the old entity ID (and therefore equals()).
            if(!open && previous!=null && previous.player().get()==p && previous.bits()==bits
                    && p.tickCount>=previous.tick() && p.tickCount-previous.tick()<200)return;
            PacketDistributor.sendToPlayer(p,new QuestState(bits,open));
            sent.remove(p);
            sent.put(p,new Sent(new java.lang.ref.WeakReference<>(p),bits,p.tickCount));
        }
    }
    public static void tick(PlayerTickEvent.Post event) {
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        if(!p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL))sent.remove(p);
        else if(p.tickCount%20==0)send(p,false);
    }
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        var level=event.getLevel();
        if(event.getHand()!=InteractionHand.MAIN_HAND || !level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
            || event.getEntity().isShiftKeyDown()) return;
        var pos=event.getPos();
        int i=pos.equals(TARGETS[8]) ? 8 : pos.equals(TARGETS[9]) ? 9 : pos.equals(TARGETS[10]) ? 10 : -1;
        if(i<0 || !level.getBlockState(pos).is(i==8 ? Blocks.NOTE_BLOCK : i==9 ? Blocks.CARTOGRAPHY_TABLE : Blocks.OCHRE_FROGLIGHT)) return;
        if(!(event.getEntity() instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()
            || p.getEyePosition().distanceToSqr(pos.getCenter())>36) return;
        int bits=progress(p);
        if((bits&255)!=255) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if(i==10 && (bits&768)!=768) {send(p,true);return;}
        if(Hearth.mark(p,"beacons",KEYS[i],true) && i==10) {
            var prize=new ItemStack(Items.ELYTRA);
            if(!p.getInventory().add(prize)) p.drop(prize,false);
        }
        if(progress(p)==COMPLETE) {
            p.addEffect(new MobEffectInstance(MobEffects.SPEED,3600,1));
            p.addEffect(new MobEffectInstance(MobEffects.HASTE,3600,1));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,300,0));
        }
        p.level().sendParticles(ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,50,.6,1,.6,.04);
        send(p,false);
    }
}
