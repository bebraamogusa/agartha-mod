package balancechecks;

import com.agartha.energy.AgarthaMachines;
import com.agartha.lower.LowerMobs;
import com.agartha.lower.LowerMonster;
import com.agartha.registry.FrontierBlocks;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("balancechecks")
public final class BalanceChecks {
    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("agartha",path); }
    public BalanceChecks(IEventBus bus) {
        var functions=DeferredRegister.<Consumer<GameTestHelper>>create(Registries.TEST_FUNCTION,"balancechecks");
        var recipe=functions.register("recipe",()->BalanceChecks::recipe);
        var salvage=functions.register("salvage",()->BalanceChecks::salvage);
        functions.register(bus);
        bus.addListener((RegisterGameTestsEvent event)->{
            var env=event.registerEnvironment(Identifier.fromNamespaceAndPath("balancechecks","suite"));
            var data=new TestData<>(env,Identifier.fromNamespaceAndPath("gardenchecks","empty"),240,0,true);
            event.registerTest(id("balance_recipe"),new FunctionGameTestInstance(recipe.getKey(),data));
            event.registerTest(id("balance_salvage"),new FunctionGameTestInstance(salvage.getKey(),data));
        });
    }

    private static CraftingInput input(Item... items) {
        int w=Math.min(items.length,3),h=(items.length+w-1)/w;
        List<ItemStack> slots=new ArrayList<>(w*h);
        for(Item item:items) slots.add(new ItemStack(item));
        while(slots.size()<w*h) slots.add(ItemStack.EMPTY);
        return CraftingInput.of(w,h,slots);
    }
    private static void recipe(GameTestHelper h) {
        var l=h.getLevel(); var manager=l.recipeAccess();
        var sand=FrontierBlocks.STAR_SAND.get().asItem();
        var shard=AgarthaMachines.AURORITE_SHARD.get();
        var dust=AgarthaMachines.STAR_DUST.get();
        var holder=manager.byKey(ResourceKey.create(Registries.RECIPE,id("star_dust"))).orElseThrow();
        h.assertTrue(holder.value() instanceof CraftingRecipe,"decoded star_dust CraftingRecipe");
        var r=(CraftingRecipe)holder.value();
        var paid=input(sand,sand,sand,sand,shard);
        h.assertTrue(r.matches(paid,l),"4 star sand + 1 aurorite shard matches");
        var out=r.assemble(paid);
        h.assertTrue(out.is(dust)&&out.getCount()==4,"exact 4 dust output");
        h.assertTrue(r.getRemainingItems(paid).stream().allMatch(ItemStack::isEmpty),"no catalyst/shard returned");
        var noShard=input(sand,sand,sand,sand);
        var old=input(sand);
        var rc=input(sand,shard);
        var tooFew=input(sand,sand,sand,shard);
        for(var illegal:new CraftingInput[]{noShard,old,rc,tooFew}){
            h.assertTrue(!r.matches(illegal,l),"single/no-shard/underpaid grids rejected");
            var other=manager.getRecipeFor(RecipeType.CRAFTING,illegal,l);
            h.assertTrue(other.isEmpty()||!other.get().value().assemble(illegal).is(dust),"no alternative unpaid dust recipe");
        }
        var building=manager.getRecipeFor(RecipeType.CRAFTING,input(Items.SAND,Items.SAND,Items.SAND,Items.SAND,Items.GLOWSTONE_DUST),l).orElseThrow();
        var buildingOut=building.value().assemble(input(Items.SAND,Items.SAND,Items.SAND,Items.SAND,Items.GLOWSTONE_DUST));
        h.assertTrue(buildingOut.is(sand)&&buildingOut.getCount()==4,"existing building star sand recipe unaffected");
        System.out.println("BALANCEQA PASS real registered crafting match/assemble: 4 star sand +1 real shard ->4 star dust, no catalyst remainder, old/underpaid alternatives rejected, star sand building recipe preserved (no physical crafting UI claim)");
        h.succeed();
    }

    private record DropSpec(Supplier<? extends EntityType<? extends LowerMonster>> type, Item old, Supplier<Item> material, int count) {}
    private static final List<DropSpec> SPECS=List.of(
        new DropSpec(LowerMobs.CORRUPTED_GUARDIAN,Items.GOLD_NUGGET,AgarthaMachines.RAW_SOLARITE,2),
        new DropSpec(LowerMobs.ICE_WRAITH,Items.SNOWBALL,AgarthaMachines.STAR_DUST,1),
        new DropSpec(LowerMobs.LIGHT_EATER,Items.GLOWSTONE_DUST,AgarthaMachines.STAR_DUST,2),
        new DropSpec(LowerMobs.CRYSTAL_SPIDER,Items.AMETHYST_SHARD,AgarthaMachines.AURORITE_SHARD,2),
        new DropSpec(LowerMobs.FORGOTTEN_AUTOMATON,Items.COPPER_INGOT,AgarthaMachines.RAW_SOLARITE,2),
        new DropSpec(LowerMobs.AGARTHA_SHADOW,Items.ECHO_SHARD,AgarthaMachines.AURORITE_SHARD,1)
    );
    private static int count(List<ItemStack> drops,Item item){return drops.stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static int total(List<ItemStack> drops){return drops.stream().mapToInt(ItemStack::getCount).sum();}
    private static LowerMonster create(ServerLevel l,BlockPos at,DropSpec spec,int slot){
        var m=spec.type().get().create(l,EntitySpawnReason.STRUCTURE);
        if(m==null)throw new IllegalStateException("could not construct "+spec.type().get());
        m.snapTo(at,0,0);m.setNoAi(true);
        if(slot>=0)m.establishEncounter(slot,at);
        return m;
    }
    private static List<ItemStack> contextLoot(ServerLevel l,ServerPlayer p,LowerMonster m,boolean killer) {
        var key=m.getType().getDefaultLootTable().orElseThrow();
        LootTable table=l.getServer().reloadableRegistries().getLootTable(key);
        if(table==LootTable.EMPTY)throw new IllegalStateException("missing loot table "+key);
        var source=killer?p.damageSources().playerAttack(p):m.damageSources().generic();
        var b=new LootParams.Builder(l).withParameter(LootContextParams.THIS_ENTITY,m)
            .withParameter(LootContextParams.ORIGIN,m.position()).withParameter(LootContextParams.DAMAGE_SOURCE,source)
            .withOptionalParameter(LootContextParams.ATTACKING_ENTITY,source.getEntity())
            .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY,source.getDirectEntity());
        if(killer)b.withParameter(LootContextParams.LAST_DAMAGE_PLAYER,p).withLuck(p.getLuck());
        return table.getRandomItems(b.create(LootContextParamSets.ENTITY),123L);
    }
    private static List<ItemStack> kill(GameTestHelper h,ServerPlayer p,LowerMonster m,boolean byPlayer) {
        ServerLevel l=h.getLevel();
        var area=m.getBoundingBox().inflate(4);
        var before=l.getEntitiesOfClass(ItemEntity.class,area).stream().map(Entity::getUUID).collect(java.util.stream.Collectors.toSet());
        try {
            h.assertTrue(l.addFreshEntity(m),"actual spawned registered lower monster");
            m.setHealth(1);
            h.assertTrue(m.hurtServer(l,byPlayer?p.damageSources().playerAttack(p):m.damageSources().generic(),16)&&!m.isAlive(),"actual server death "+m.getType());
            var made=l.getEntitiesOfClass(ItemEntity.class,area,x->!before.contains(x.getUUID()));
            var out=made.stream().map(x->x.getItem().copy()).toList();
            made.forEach(Entity::discard);
            return out;
        }finally{m.discard();}
    }
    private static void salvage(GameTestHelper h){
        ServerLevel l=h.getLevel();BlockPos at=h.absolutePos(new BlockPos(1,2,1));
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
            l.setBlockAndUpdate(at.offset(x,-1,z),Blocks.STONE.defaultBlockState());
            for(int y=0;y<4;y++)l.setBlockAndUpdate(at.offset(x,y,z),Blocks.AIR.defaultBlockState());
        }
        var cookie=CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(),"balancetest"),false);
        var p=new ServerPlayer(l.getServer(),l,cookie.gameProfile(),cookie.clientInformation());
        var conn=new Connection(PacketFlow.SERVERBOUND);new EmbeddedChannel(conn);l.getServer().getPlayerList().placeNewPlayer(conn,p,cookie);
        p.setGameMode(GameType.SURVIVAL);p.snapTo(at,0,0);p.hasChangedDimension();p.connection.markClientLoaded();p.getInventory().clearContent();
        var spot=at.south(2);
        try{
            for(int i=0;i<SPECS.size();i++){
                var spec=SPECS.get(i);var material=spec.material().get();
                var assigned=create(l,spot,spec,i);
                var with=contextLoot(l,p,assigned,true);
                h.assertTrue(count(with,spec.old())==1&&count(with,material)==spec.count()&&total(with)==1+spec.count(),"real loot table correct assigned slot "+i);
                h.assertTrue(contextLoot(l,p,assigned,false).isEmpty(),"environment context no paid salvage "+i);
                var paid=kill(h,p,assigned,true);
                h.assertTrue(count(paid,spec.old())==1&&count(paid,material)==spec.count()&&total(paid)==1+spec.count(),"real death drops old+salvage "+i);
                var unassigned=create(l,spot,spec,-1);
                var noSlot=contextLoot(l,p,unassigned,true);
                h.assertTrue(count(noSlot,spec.old())==1&&total(noSlot)==1,"unassigned mob retains old drop only "+i);
                var wrong=create(l,spot,spec,(i+1)%SPECS.size());
                var mismatch=contextLoot(l,p,wrong,true);
                h.assertTrue(count(mismatch,spec.old())==1&&total(mismatch)==1,"different cached encounter slot rejected "+i);
                wrong.discard();
                var ordinary=kill(h,p,unassigned,true);
                h.assertTrue(count(ordinary,spec.old())==1&&total(ordinary)==1,"actual unassigned death keeps old drop only "+i);
            }
            var defense=create(l,spot,SPECS.get(4),4);
            defense.getPersistentData().putString("sun_defense_run","qa_balance_defense");
            h.assertTrue(kill(h,p,defense,true).isEmpty(),"actual tagged defense death yields no loot");
            var env=create(l,spot,SPECS.get(0),0);
            h.assertTrue(kill(h,p,env,false).isEmpty(),"actual non-player death yields no loot");
            System.out.println("BALANCEQA PASS six actual registered loot tables + twelve real deaths (6 assigned,6 unassigned), wrong slot/environment controls and tagged defense no drops, exact old drops preserved. Assigned NBT seeded fixture, not natural dungeon route.");
            h.succeed();
        }finally{l.getServer().getPlayerList().remove(p);}
    }
}
