package decorbookchecks;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("decorbookchecks")
public final class DecorBookChecks {
    private static Identifier id(String path){return Identifier.fromNamespaceAndPath("agartha",path);}
    private static ResourceKey<Recipe<?>> key(String path){return ResourceKey.create(Registries.RECIPE,id(path));}
    private static final String[] SOURCES={
        "agarthan_lantern","agarthan_marble","ancient_bronze","ancient_bronze_tiles",
        "aurorite_glass","carved_frieze","deep_agarthan_bricks","frosted_marble_tiles",
        "gilded_agarthan_marble","polar_glass","polished_agarthan_marble",
        "solar_marble_tiles","star_mosaic"
    };
    private static List<String> variants(String stem,String base){
        List<String> names=new ArrayList<>();
        for(String shape:List.of("slab","stairs","wall")){
            names.add(stem+"_"+shape);
            names.add(stem+"_"+shape+"_from_"+base+"_stonecutting");
        }
        return names;
    }
    private static List<String> expected(String source){
        return switch(source){
            case "agarthan_lantern" -> List.of("aurora_cage_lantern","sun_cage_lantern");
            case "agarthan_marble" -> List.of("deep_agarthan_bricks","frosted_marble_tiles_from_agarthan_marble_stonecutting");
            case "ancient_bronze" -> List.of("ancient_bronze_tiles_from_ancient_bronze_stonecutting","bronze_grille","bronze_pillar_from_ancient_bronze_stonecutting");
            case "ancient_bronze_tiles" -> variants("ancient_bronze_tile",source);
            case "aurorite_glass" -> List.of("aurorite_glass_pane");
            case "carved_frieze" -> List.of("carved_frieze_slab","carved_frieze_slab_from_carved_frieze_stonecutting");
            case "deep_agarthan_bricks" -> variants("deep_agarthan_brick",source);
            case "frosted_marble_tiles" -> variants("frosted_marble_tile",source);
            case "gilded_agarthan_marble" -> List.of("solar_marble_tiles_from_gilded_agarthan_marble_stonecutting");
            case "polar_glass" -> List.of("aurorite_glass");
            case "polished_agarthan_marble" -> List.of("carved_frieze_from_polished_agarthan_marble_stonecutting");
            case "solar_marble_tiles" -> variants("solar_marble_tile",source);
            case "star_mosaic" -> List.of("aurora_mosaic","moon_mosaic","sun_mosaic");
            default -> throw new IllegalStateException(source);
        };
    }
    public DecorBookChecks(IEventBus bus){
        var tests=DeferredRegister.<Consumer<GameTestHelper>>create(Registries.TEST_FUNCTION,"decorbookchecks");
        var book=tests.register("recipe_book",()->DecorBookChecks::recipeBook);
        tests.register(bus);
        bus.addListener((RegisterGameTestsEvent event)->{
            var env=event.registerEnvironment(id("decor_recipe_book_env"));
            var data=new TestData<>(env,Identifier.fromNamespaceAndPath("gardenchecks","empty"),180,0,true);
            event.registerTest(id("decor_recipe_book"),new FunctionGameTestInstance(book.getKey(),data));
        });
    }
    private static ServerPlayer mock(ServerLevel l,BlockPos at){
        var cookie=CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(),"decorbook-qa"),false);
        var p=new ServerPlayer(l.getServer(),l,cookie.gameProfile(),cookie.clientInformation());
        var connection=new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        l.getServer().getPlayerList().placeNewPlayer(connection,p,cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.snapTo(at,0,0);
        p.hasChangedDimension();
        p.connection.markClientLoaded();
        return p;
    }
    // Real vanilla ServerPlayer inventory menu listeners invoke the criterion.
    // No p.getAdvancements().award() and no direct recipe-book grant bypass.
    private static void inventory(ServerPlayer p,ItemStack stack){
        p.getInventory().setItem(10,stack);
        p.getInventory().setChanged();
        p.inventoryMenu.broadcastChanges();
    }
    private static int known(ServerPlayer p,Set<ResourceKey<Recipe<?>>> recipes){
        return (int)recipes.stream().filter(p.getRecipeBook()::contains).count();
    }
    private static void recipeBook(GameTestHelper h){
        ServerLevel l=h.getLevel();
        var advancementManager=l.getServer().getAdvancements();
        Map<String,AdvancementHolder> holders=new LinkedHashMap<>();
        Set<ResourceKey<Recipe<?>>> all=new LinkedHashSet<>();
        for(String source:SOURCES){
            var holder=advancementManager.get(id("recipes/decor10_agartha_"+source));
            h.assertTrue(holder!=null,"missing inventory unlock for "+source);
            holders.put(source,holder);
            var expected=new LinkedHashSet<>(expected(source).stream().map(DecorBookChecks::key).toList());
            var rewards=holder.value().rewards();
            h.assertTrue(new LinkedHashSet<>(rewards.recipes()).equals(expected)
                && rewards.recipes().size()==expected.size(),"expected exact recipe reward set "+source);
            h.assertTrue(rewards.experience()==0&&rewards.loot().isEmpty()&&rewards.function().isEmpty(),"recipe advancement never gives loot, XP or functions");
            h.assertTrue(holder.value().criteria().keySet().equals(Set.of("has_source")),"one actual criterion per source");
            for(var k:expected){
                h.assertTrue(l.recipeAccess().byKey(k).isPresent(),"missing real RecipeManager registry "+k.identifier());
                h.assertTrue(all.add(k),"duplicate recipe hidden by grouped totals "+k.identifier());
            }
        }
        h.assertTrue(holders.size()==13&&all.size()==40,"exact 13 rewards / 40 registered recipes");
        var p=mock(l,h.absolutePos(new BlockPos(1,2,1)));
        try{
            h.assertTrue(known(p,all)==0 && holders.values().stream().noneMatch(a->p.getAdvancements().getOrStartProgress(a).isDone()),"new survival player has no decor unlocks");
            inventory(p,new ItemStack(Items.COBBLESTONE,1));
            h.assertTrue(known(p,all)==0,"unrelated inventory change doesn't unlock any decor recipe");
            int xp=p.totalExperience,unlocked=0;
            Set<ResourceKey<Recipe<?>>> acquired=new LinkedHashSet<>();
            for(String source:SOURCES){
                var item=BuiltInRegistries.ITEM.getValue(id(source));
                h.assertTrue(item!=Items.AIR,"source is real registered item "+source);
                // Replace a real inventory slot, broadcast menu changes; vanilla listeners trigger criteria.
                inventory(p,new ItemStack(item,1));
                var advancement=holders.get(source);
                h.assertTrue(p.getAdvancements().getOrStartProgress(advancement).isDone(),"real menu inventory trigger "+source);
                acquired.addAll(expected(source).stream().map(DecorBookChecks::key).toList());
                unlocked+=expected(source).size();
                h.assertTrue(known(p,all)==unlocked&&acquired.stream().allMatch(p.getRecipeBook()::contains),"only correct group unlocked "+source);
                h.assertTrue(p.getInventory().getItem(10).is(item)&&p.getInventory().getItem(10).getCount()==1,"source item not consumed or duplicated");
            }
            h.assertTrue(unlocked==40&&known(p,all)==40,"all 40 recipes discovered");
            inventory(p,ItemStack.EMPTY);
            inventory(p,new ItemStack(BuiltInRegistries.ITEM.getValue(id(SOURCES[0])),1));
            h.assertTrue(known(p,all)==40&&p.totalExperience==xp&&p.getInventory().getItem(10).getCount()==1,"repeated source doesn't duplicate rewards");
            System.out.println("DECORBOOK actual server recipe registries=40 advancements=13 vanilla menu-trigger unlocks=40 negative control/repeat PASS");
            h.succeed();
        }finally{
            l.getServer().getPlayerList().remove(p);
        }
    }
}
