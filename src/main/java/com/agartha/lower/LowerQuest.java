package com.agartha.lower;

import com.agartha.energy.AgarthaMachines;
import com.agartha.teleport.AgarthaTeleport;
import com.agartha.worldgen.Archive;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Additional per-player advancements. Original I–V IDs and their HUD protocol remain untouched. */
public final class LowerQuest {
    private static final String[] ORIGINAL={"hearth/market","hearth/lamps","hearth/feast","archive/signals","hearth/beacons"};
    private static final String[] IDS={"whisper_of_crystals","lost_expedition","city_under_city","forgotten_names","last_forge"};
    private static final String[] TITLES={"vi","vii","viii","ix","x"};
    private static final Identifier LEGACY=key("agartha");
    private static final Identifier CAVES=Identifier.fromNamespaceAndPath("agartha","crystal_caves");
    private static final Identifier FOREST=Identifier.fromNamespaceAndPath("agartha","silver_forest");
    private LowerQuest(){}
    private static Identifier key(String path){return Identifier.fromNamespaceAndPath("agartha",path);}
    private static boolean done(ServerPlayer p,String path){
        var a=p.level().getServer().getAdvancements().get(key(path));
        return a!=null&&p.getAdvancements().getOrStartProgress(a).isDone();
    }
    public static boolean oldComplete(ServerPlayer p){
        for(String id:ORIGINAL)if(!done(p,id))return false;
        return true;
    }
    public static boolean complete(ServerPlayer p,int chapter){
        return chapter>=6&&chapter<=10&&done(p,"lower/"+IDS[chapter-6]);
    }
    public static boolean allComplete(ServerPlayer p){
        if(!oldComplete(p))return false;
        for(int i=6;i<=10;i++)if(!complete(p,i))return false;
        return true;
    }
    public static boolean eligibleEntry(ServerPlayer p){return oldComplete(p)&&complete(p,6)&&complete(p,7);}
    static boolean award(ServerPlayer p,int chapter,String criterion){
        var a=p.level().getServer().getAdvancements().get(key("lower/"+IDS[chapter-6]));
        return a!=null&&p.getAdvancements().award(a,criterion);
    }
    public static boolean criterion(ServerPlayer p,int chapter,String name){
        if(chapter<6||chapter>10)return false;
        var a=p.level().getServer().getAdvancements().get(key("lower/"+IDS[chapter-6]));
        if(a==null)return false;
        var c=p.getAdvancements().getOrStartProgress(a).getCriterion(name);
        return c!=null&&c.isDone();
    }
    public static int journal(ServerPlayer p){
        p.sendSystemMessage(tr("journal").withStyle(ChatFormatting.GOLD));
        if(!oldComplete(p)){say(p,"old_first");return 0;}
        for(int i=0;i<IDS.length;i++){
            int chapter=i+6;
            p.sendSystemMessage(Component.translatable("lower.agartha.title."+TITLES[i])
                .append(Component.translatable(complete(p,chapter)?"lower.agartha.done":"lower.agartha.pending"))
                .withStyle(complete(p,chapter)?ChatFormatting.GREEN:ChatFormatting.GRAY));
            if(!complete(p,chapter)){
                if(chapter==9){
                    if(!criterion(p,9,"ruins"))say(p,"hint.ruins");
                    if(!criterion(p,9,"crypt"))say(p,"hint.crypt");
                    if(!criterion(p,9,"archive"))say(p,"hint.archive");
                    if(threeRecords(p))say(p,"hint.restore");
                }else say(p,"hint."+TITLES[i]);
                if(chapter==8||chapter==10) supplySummary(p);
                break;
            }
        }
        if(allComplete(p))say(p,"complete");
        if(p.level().dimension().equals(LowerAgartha.LOWER_LEVEL))say(p,"hint.exit");
        return 1;
    }
    private static net.minecraft.network.chat.MutableComponent tr(String id){return Component.translatable("lower.agartha."+id);}
    static void say(ServerPlayer p,String id){p.sendSystemMessage(tr(id));}
    private static boolean living(ServerPlayer p){return p.isAlive()&&!p.isSpectator();}
    private static boolean biome(ServerPlayer p,Identifier id){
        return p.level().getBiome(p.blockPosition()).unwrapKey().map(k->k.identifier().equals(id)).orElse(false);
    }
    // Old FULL chunks retain the city biome. Accept only the exposed surface right
    // at the original bearings, never an underground shortcut or a fly-over.
    private static boolean legacySurface(ServerPlayer p, int x, int z){
        BlockPos at=p.blockPosition();
        if(Math.abs(at.getX()-x)>2 || Math.abs(at.getZ()-z)>2 || at.getY()<84
                || at.getY()>192 || !biome(p,LEGACY)) return false;
        var level=p.level();
        if(!level.canSeeSky(at)||!level.getBlockState(at.above()).getCollisionShape(level,at.above()).isEmpty())return false;
        // A fixed biome may still contain the expedition cache. The chest's
        // lid is below a full block, so standing on it floors to the chest Y.
        boolean cache=x==808 && at.getX()==x && at.getZ()==z;
        if(cache && level.getBlockState(at).is(Blocks.CHEST))return p.getY()-at.getY()>=.875;
        var support=level.getBlockState(at.below());
        return (support.isFaceSturdy(level,at.below(),net.minecraft.core.Direction.UP) || cache && support.is(Blocks.CHEST))
            && level.getBlockState(at).getCollisionShape(level,at).isEmpty();
    }
    /** Exploration remains possible in already-generated 0.10 terrain even if a chest/crystal was harvested. */
    public static void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p)||p.tickCount%20!=0)return;
        com.agartha.sun.ServiceLine.tick(p);
        if(!living(p)||!p.level().dimension().equals(AgarthaTeleport.AGARTHA_LEVEL))return;
        ServiceRecords.welcome(p);
        if(!oldComplete(p))return;
        if(!complete(p,6)&&!p.getPersistentData().getBooleanOr("agartha_lower_notice",false)){
            p.getPersistentData().putBoolean("agartha_lower_notice",true);say(p,"notice");say(p,"hint.vi");
        }
        BlockPos at=p.blockPosition();
        if(!complete(p,6)&&(legacySurface(p,-856,0)||Math.abs(at.getX()+856)<=17&&Math.abs(at.getZ())<=13&&at.getY()>=79&&at.getY()<=91&&
            biome(p,CAVES)&&p.level().getBlockState(at.above()).getCollisionShape(p.level(),at.above()).isEmpty())){
            if(award(p,6,"explored")){say(p,"lore.cave");say(p,"hint.vii");}
        }else if(complete(p,6)&&!complete(p,7)&&(legacySurface(p,808,24)||Math.abs(at.getX()-808)<=7&&Math.abs(at.getZ()-24)<=7&&
            at.getY()>=84&&at.getY()<=112&&biome(p,FOREST))){
            if(award(p,7,"found")){say(p,"lore.expedition");say(p,"hint.viii");}
        }
    }
    static void entered(ServerPlayer p){
        if(eligibleEntry(p)&&p.level().dimension().equals(LowerAgartha.LOWER_LEVEL)&&award(p,8,"descended")){
            say(p,"lore.descent");say(p,"hint.ruins");say(p,"hint.crypt");say(p,"hint.archive");say(p,"hint.exit");
            if(!complete(p,10))supplySummary(p);
        }
    }
    private static boolean threeRecords(ServerPlayer p){
        return criterion(p,9,"ruins")&&criterion(p,9,"crypt")&&criterion(p,9,"archive");
    }
    private static void feedback(ServerPlayer p,BlockPos at){
        p.level().playSound(null,at,SoundEvents.AMETHYST_BLOCK_RESONATE,SoundSource.BLOCKS,.65F,1.1F);
        p.level().sendParticles(ParticleTypes.END_ROD,at.getX()+.5,at.getY()+.8,at.getZ()+.5,14,.32,.5,.32,.02);
    }
    private static void cancel(PlayerInteractEvent.RightClickBlock event){
        event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);
    }
    public static void interact(PlayerInteractEvent.RightClickBlock event){
        if(event.getHand()!=InteractionHand.MAIN_HAND||!(event.getEntity() instanceof ServerPlayer p)||!living(p)||
            p.getEyePosition().distanceToSqr(event.getPos().getCenter())>36)return;
        BlockPos at=event.getPos();var level=p.level();
        if(ServiceRecords.use(p,at)){cancel(event);return;}
        if(level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)){
            if(at.equals(LowerAgartha.UPPER_PANEL)&&Archive.isScreen(level,at)&&p.isShiftKeyDown()){
                cancel(event);LowerAgartha.enter(p);
            }else if(at.getX()==808&&at.getZ()==24&&at.getY()>=84&&at.getY()<=112&&level.getBlockState(at).is(Blocks.CHEST)
                && oldComplete(p)&&complete(p,6)&&(biome(p,FOREST)||legacySurface(p,808,24))){
                if(award(p,7,"found")){say(p,"lore.expedition");say(p,"hint.viii");}
                // Don't cancel: the real loot chest remains usable by everyone.
            }
            return;
        }
        if(!level.dimension().equals(LowerAgartha.LOWER_LEVEL))return;
        if(at.equals(LowerDungeon.EXIT_PANEL)&&level.getBlockState(at).is(Blocks.REINFORCED_DEEPSLATE)){
            cancel(event);LowerAgartha.exit(p);return;
        }
        if(at.equals(LowerDungeon.FORGE)&&level.getBlockState(at).is(AgarthaMachines.SUN_FORGE.get())){
            if(complete(p,10))return;
            cancel(event);
            if(!p.isShiftKeyDown()){say(p,"hint.x");return;}
            if(repair(p))feedback(p,at);
            return;
        }
        String record=null;
        if(at.equals(LowerDungeon.RECORD_RUINS)&&level.getBlockState(at).is(Blocks.CARTOGRAPHY_TABLE))record="ruins";
        if(at.equals(LowerDungeon.RECORD_CRYPT)&&level.getBlockState(at).is(Blocks.NOTE_BLOCK))record="crypt";
        if(at.equals(LowerDungeon.RECORD_ARCHIVE)&&level.getBlockState(at).is(Blocks.CHISELED_BOOKSHELF))record="archive";
        if(at.equals(LowerDungeon.RESTORE_PANEL)&&level.getBlockState(at).is(Blocks.LODESTONE))record="restore";
        if(record==null)return;
        cancel(event);
        if(!oldComplete(p)||!complete(p,6)||!complete(p,7)){
            say(p,"entry_locked");return;
        }
        // If a valid player was disconnected during dimension arrival, reaching an actual lower panel recovers VIII.
        if(!complete(p,8))entered(p);
        if(!complete(p,8)){say(p,"entry_locked");return;}
        if(record.equals("restore")){
            if(!threeRecords(p)){say(p,"restore_locked");return;}
            if(award(p,9,"restored")){feedback(p,at);say(p,"lore.restored");say(p,"hint.x");}
            else say(p,"lore.restored");
        }else{
            if(award(p,9,record))feedback(p,at);
            say(p,"lore."+record);
            if(threeRecords(p)&&!complete(p,9))say(p,"hint.restore");
        }
    }
    private record ForgeSupplies(int ingots,int hearts){}
    private static ForgeSupplies supplies(ServerPlayer p){
        int ingots=0,hearts=0;
        for(int i=0;i<p.getInventory().getContainerSize();i++){
            var stack=p.getInventory().getItem(i);
            if(stack.is(AgarthaMachines.SOLARITE_INGOT.get()))ingots+=stack.getCount();
            if(stack.is(AgarthaMachines.CRYSTAL_HEART.get()))hearts+=stack.getCount();
        }
        return new ForgeSupplies(ingots,hearts);
    }
    public static boolean hasMaterials(ServerPlayer p){
        var s=supplies(p);return s.ingots()>=2&&s.hearts()>=1;
    }
    private static void supplySummary(ServerPlayer p){
        var stock=supplies(p);
        p.sendSystemMessage(tr("supplies.status").append(Component.translatable("lower.agartha.supplies.count",stock.ingots(),stock.hearts())),false);
        if(stock.ingots()<2||stock.hearts()<1)say(p,"supplies.help");
        else say(p,"supplies.ready");
    }
    /** Read-only in any dimension: actual repair recipe, no grants or altered progression. */
    public static int supplyGuide(ServerPlayer p){
        supplySummary(p);
        say(p,"supplies.solarite");
        say(p,"supplies.heart");
        say(p,"supplies.craft");
        say(p,"supplies.return");
        return 1;
    }
    private static int heartSlot(ServerPlayer p){
        for(int i=0;i<p.getInventory().getContainerSize();i++)
            if(p.getInventory().getItem(i).is(AgarthaMachines.CRYSTAL_HEART.get()))return i;
        return -1;
    }
    /** All validation and deduction occur on server, in one interaction. A completed player never pays again. */
    public static boolean repair(ServerPlayer p){
        if(!living(p)||!p.level().dimension().equals(LowerAgartha.LOWER_LEVEL)||!oldComplete(p)||
            !complete(p,6)||!complete(p,7)||!complete(p,8)||!complete(p,9)||complete(p,10)||
            p.getEyePosition().distanceToSqr(LowerDungeon.FORGE.getCenter())>36 ||
            !p.level().getBlockState(LowerDungeon.FORGE).is(AgarthaMachines.SUN_FORGE.get())){
            say(p,"forge_locked");return false;
        }
        var held=p.getMainHandItem();
        if(held.isEmpty()&&p.isShiftKeyDown()&&ServiceRecords.hasKit(p)){
            if(!ServiceRecords.tuned(p)){
                p.sendSystemMessage(Component.translatable("service.agartha.mismatch","I".repeat(ServiceRecords.dial(p,"collar")),"I".repeat(ServiceRecords.dial(p,"lens"))));
                return false;
            }
            if(!award(p,10,"repaired"))return false;
            ServiceRecords.say(p,"forge");say(p,"complete");return true;
        }
        int heart=heartSlot(p);
        if(!held.is(AgarthaMachines.SOLARITE_INGOT.get())||held.getCount()<2||heart<0){say(p,"forge_materials");supplySummary(p);return false;}
        if(!award(p,10,"repaired"))return false;
        if(!p.isCreative()){
            held.shrink(2);p.getInventory().removeItem(heart,1);p.getInventory().setChanged();
        }
        say(p,"lore.forge");say(p,"complete");
        return true;
    }
}
