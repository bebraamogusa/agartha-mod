package routeqa;

import com.agartha.registry.AgarthaItems;
import com.agartha.teleport.AgarthaTeleport;
import com.mojang.logging.LogUtils;
import java.io.File;
import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("routeqa")
public class RouteQA {
    private volatile boolean started, done, respawned;
    private volatile int tick;
    private int shot;
    private static final int[] SHOTS = {30, 55, 93, 220, 265, 325, 360, 466, 505, 870, 930, 1010, 1070, 1160, 1410, 1460, 1510, 1560, 1610, 1660, 1710, 1810, 1930, 1980, 2030, 2650, 2660, 2710, 2750, 2790, 2830};
    private static final int[] MASKS = {0, 1, 3, 2, 6, 7, 5, 4, 5};

    private static void press(ServerPlayer p, BlockPos pos) {
        p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }
    private boolean failed;
    private volatile boolean legacy;
    private volatile boolean aurora;
    private boolean guiSaved, previousHideGui;
    private String world;
    private BlockPos origin;
    private ItemStack savedMain = ItemStack.EMPTY, savedOff = ItemStack.EMPTY;
    private int beforePrize;

    public RouteQA() {
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::server);
        NeoForge.EVENT_BUS.addListener(this::frame);
    }

    private final long[] frames = new long[20000];
    private final long[] ticks = new long[710];
    private int frameCount;
    private long lastFrame;

    private void frame(net.neoforged.neoforge.client.event.RenderFrameEvent.Post event) {
            if (tick < 10 || tick > 620) return;
        long now = System.nanoTime();
        if (lastFrame != 0 && frameCount < frames.length) frames[frameCount++] = now-lastFrame;
        lastFrame = now;
    }

    private static void report(String metric, long[] samples, int n) {
        long[] valid = java.util.Arrays.stream(samples,0,n).filter(t -> t > 0).sorted().toArray();
        if (valid.length == 0) return;
        LogUtils.getLogger().info("ROUTEQA {} count={} medianMs={} p95Ms={}",metric,valid.length,
            valid[valid.length/2]/1e6,valid[(int)Math.ceil(.95*valid.length)-1]/1e6);
    }

    private void client(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (!new File(mc.gameDirectory, "routeqa.flag").isFile()) return;
        if (aurora && started) {
            if (!guiSaved) {
                previousHideGui = mc.options.hideGui;
                guiSaved = true;
                mc.options.hideGui = true;
            }
            if (mc.player != null && shot < 2 && tick >= (shot == 0 ? 120 : 420)) {
                String name = world + "-" + (++shot) + ".png";
                net.minecraft.client.Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1,
                    message -> LogUtils.getLogger().info("ROUTEQA screenshot {}", message.getString()));
            }
        }
        if (!aurora && !legacy && started && tick >= 40 && tick <= 90) mc.options.keyUse.setDown(tick < 85 && mc.screen == null);
        if (!aurora && !legacy && started && mc.player != null && shot < SHOTS.length && tick >= SHOTS[shot]) {
            String name = world + "-" + (++shot) + ".png";
            net.minecraft.client.Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1,
                message -> LogUtils.getLogger().info("ROUTEQA screenshot {}", message.getString()));
        }
        if (done) {
            done = false;
            if (guiSaved) {
                mc.options.hideGui = previousHideGui;
                guiSaved = false;
            }
            report("frame",frames,frameCount); report("server",ticks,620);
            mc.disconnectFromWorld(net.minecraft.network.chat.Component.literal("QA"));
            mc.stop();
            return;
        }
        if (started && mc.player != null && mc.screen instanceof DeathScreen && mc.player.isDeadOrDying()) {
            mc.player.respawn();
            mc.setScreen(null);
            respawned = true;
        }
        if (!started && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            if (new File(mc.gameDirectory, "aurora-qa.flag").isFile()) {
                world = "AuroraQA-2029";
                if (new File(mc.gameDirectory, "saves/" + world).exists()) {
                    LogUtils.getLogger().warn("ROUTEQA BLOCKED AuroraQA world already exists");
                    started = done = true;
                    return;
                }
                aurora = started = true;
                mc.createWorldOpenFlows().createFreshLevel(world,
                    new LevelSettings(world, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT,
                        false, WorldDataConfiguration.DEFAULT),
                    new WorldOptions(2029, true, false), WorldPresets::createNormalWorldDimensions, mc.screen);
                return;
            }
            if (new File(mc.gameDirectory, "legacy-qa.flag").isFile()) {
                var copy = new File(mc.gameDirectory, "saves/AgLegacyCopy02");
                try {
                    if (!new File(copy, "level.dat").isFile()
                            || !new File(copy, ".routeqa-used").createNewFile()) {
                        LogUtils.getLogger().warn("ROUTEQA BLOCKED legacy requires a fresh AgLegacyCopy02");
                        started = done = true;
                        return;
                    }
                } catch (java.io.IOException error) {
                    LogUtils.getLogger().error("ROUTEQA BLOCKED cannot mark legacy copy", error);
                    started = done = true;
                    return;
                }
                world = "Route2029";
                legacy = true;
                started = true;
                mc.createWorldOpenFlows().openWorld("AgLegacyCopy02", () -> done = true);
                return;
            }
            long seed = new File(mc.gameDirectory, "third.flag").exists() ? 314159 :
                new File(mc.gameDirectory, "second.flag").exists() ? 982451653 : 2029;
            world = "Trail07-" + seed;
            if (new File(mc.gameDirectory, "saves/" + world).exists()) return;
            started = true;
            mc.createWorldOpenFlows().createFreshLevel(world,
                new LevelSettings(world, GameType.SURVIVAL, LevelSettings.DifficultySettings.DEFAULT,
                    false, WorldDataConfiguration.DEFAULT),
                new WorldOptions(seed, true, false), WorldPresets::createNormalWorldDimensions, mc.screen);
        }
    }

    private void check(boolean ok, String label) {
        failed |= !ok;
        LogUtils.getLogger().info("ROUTEQA {} {}", ok ? "PASS" : "FAIL", label);
    }

    private static int count(ServerPlayer player, net.minecraft.world.item.Item item) {
        int n=0;
        var inv=player.getInventory();
        for (int i=0;i<inv.getContainerSize();i++) {
            var stack=inv.getItem(i);
            if (stack.is(item)) n+=stack.getCount();
        }
        return n;
    }

    private static boolean criterion(ServerPlayer player, String name, String bit) {
        var id = net.minecraft.resources.Identifier.fromNamespaceAndPath("agartha","hearth/"+name);
        var entry = player.level().getServer().getAdvancements().get(id);
        if (entry == null) return false;
        var value = player.getAdvancements().getOrStartProgress(entry).getCriterion(bit);
        return value != null && value.isDone();
    }

    private static java.util.List<com.agartha.worldgen.Resident> household(
            net.minecraft.world.level.Level level, int x) {
        var home=new BlockPos(x,89,118);
        return level.getEntitiesOfClass(com.agartha.worldgen.Resident.class,
            new net.minecraft.world.phys.AABB(home).inflate(24)).stream()
            .filter(r -> r.getHomePosition().equals(home)).toList();
    }

    private void stairs(net.minecraft.world.level.Level level) {
        boolean north=true, south=true;
        for (int step=0;step<8;step++) {
            for (int x : new int[]{46,47}) {
                var p=new BlockPos(x,89+step,44-step);
                north &= level.getBlockState(p).is(Blocks.QUARTZ_STAIRS)
                    && level.getBlockState(p.above()).isAir() && level.getBlockState(p.above(2)).isAir();
            }
            for (int x : new int[]{49,50}) {
                var p=new BlockPos(x,97+step,37+step);
                south &= level.getBlockState(p).is(Blocks.QUARTZ_STAIRS)
                    && level.getBlockState(p.above()).isAir() && level.getBlockState(p.above(2)).isAir();
            }
        }
        check(north,"north stairs headroom");
        check(south,"south stairs headroom");
        check(level.getBlockState(new BlockPos(46,96,36)).isSolidRender(),"stair landing");
        var sill=level.getBlockState(new BlockPos(48,88,67));
        check(sill.is(Blocks.QUARTZ_BRICKS) || sill.is(Blocks.SMOOTH_QUARTZ)
            || sill.is(Blocks.QUARTZ_STAIRS) || sill.is(Blocks.CHISELED_QUARTZ_BLOCK),"temple quartz sill");
    }

    private void homes(net.minecraft.world.level.Level level) {
        for (int sign : new int[]{-1,1}) for (int col : new int[]{70,86,102})
            for (int z : new int[]{118,146}) {
                int x=sign*col;
                level.getChunk(x>>4,z>>4);
                boolean clear=true;
                for (int dz=-6;dz<=6;dz++) for (int y : new int[]{89,90}) {
                    var state=level.getBlockState(new BlockPos(x,y,z+dz));
                    clear &= state.isAir() || state.is(Blocks.BLUE_CARPET);
                }
                check(clear,"house passage "+x+","+z);
            }
    }

    private void server(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (!started || !server.isSingleplayer() || !world.equals(server.getWorldData().getLevelName())
            || server.getPlayerList().getPlayers().isEmpty()) return;
        var player = server.getPlayerList().getPlayers().getFirst();
        if (!player.connection.hasClientLoaded()) return;
        var level = player.level();
        if (aurora) {
            switch (++tick) {
                case 20 -> check(com.agartha.transition.AgarthaTransition.travel(player,false), "aurora travel");
                case 100 -> {
                    check(level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL), "aurora dimension");
                    if (!failed) player.teleportTo(level,0.5,92,190.5,Set.of(),180,-32,true);
                    else done = true;
                }
                case 450 -> {
                    check(!failed && shot == 2, "aurora frames");
                    done = true;
                }
            }
            return;
        }
        if (legacy) {
            if (++tick == 30) {
                check(level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
                    && player.getPersistentData().contains("agartha_return"), "legacy arrival and tag");
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack(),"agartha return");
            }
            if (tick == 150) {
                check(level == server.overworld() && !player.getPersistentData().contains("agartha_return"),"legacy return");
                check(!failed,"legacy complete");
                done = true;
            }
            return;
        }
        if (tick >= 10 && tick < 620) ticks[tick] = server.getTickTimesNanos()[(server.getTickCount()-1)%100];
        switch (++tick) {
            case 10 -> {
                origin = player.blockPosition();
                LogUtils.getLogger().info("ROUTEQA seed {} origin {} {}", level.getSeed(), origin,
                    level.getBlockState(origin.below()));
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AgarthaItems.WHITE_MONSTER.get(), 2));
            }
            case 115 -> check(player.getMainHandItem().getCount() >= 1, "no double debit");
            case 192 -> {
                if (level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL))
                    player.teleportTo(level, 0.5,92,152.5, Set.of(),180,0,true);
            }
            case 230 -> {
                check(player.getMainHandItem().getCount() == 1, "single debit");
                check(level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL)
                    && player.blockPosition().equals(new BlockPos(0, 92, 152))
                    && level.getBlockState(player.blockPosition().below()).is(Blocks.BLUE_ICE), "arrival");
                check(level.getBlockState(new BlockPos(0, 100, 135)).is(Blocks.SEA_LANTERN), "arch");
                check(level.getBlockState(new BlockPos(0, 88, 113)).is(Blocks.BLUE_ICE), "tower");
                check(level.getBlockState(new BlockPos(-2,89,97)).is(Blocks.QUARTZ_STAIRS)
                    && level.getBlockState(new BlockPos(-2,92,93)).is(Blocks.CHISELED_QUARTZ_BLOCK)
                    && level.getBlockState(new BlockPos(1,93,94)).is(Blocks.QUARTZ_STAIRS), "stair turn");
                check(level.getBlockState(new BlockPos(0, 91, 165)).is(Blocks.QUARTZ_STAIRS), "bridge step");
                check(level.getBlockState(new BlockPos(5, 90, 101)).is(Blocks.SEA_LANTERN), "hall lighting");
                if (!failed) player.teleportTo(level, 0.5, 92, 142.5, Set.of(), 180, 0, true);
            }
            case 280 -> {
                if (!failed) player.teleportTo(level, 0.5, 89, 106.5, Set.of(), 180, 0, true);
            }
            case 335 -> {
                check(player.blockPosition().equals(new BlockPos(0,89,106)), "inside tower");
                if (!failed) player.teleportTo(level,7.5,89,108.5,Set.of(),180,23,true);
            }
            case 375,385,395,405,415,425,435,445,455 -> {
                if (failed) break;
                int i = (tick-375)/10;
                int mask = MASKS[i];
                if (i > 0) press(player,new BlockPos(4+3*Integer.numberOfTrailingZeros(mask ^ MASKS[i-1]),89,106));
                var door = level.getBlockState(new BlockPos(9,89,101));
                int actual = 0;
                for (int k=0;k<3;k++) {
                    if (level.getBlockState(new BlockPos(4+3*k,89,106)).getValue(BlockStateProperties.LIT)) actual |= 1 << k;
                }
                check(actual == mask,"switches " + mask);
                boolean open = mask == 5;
                check(door.is(Blocks.IRON_DOOR) && door.getValue(BlockStateProperties.OPEN) == open
                    && level.getBlockState(new BlockPos(7,89,98)).is(open ? Blocks.WATER_CAULDRON : Blocks.CAULDRON)
                    && level.getBlockState(new BlockPos(11,89,99)).is(open ? Blocks.POTTED_OAK_SAPLING : Blocks.POTTED_DEAD_BUSH),
                    "garden mask " + mask);
            }
            case 475 -> {
                if (!failed) player.teleportTo(level,9.5,89,100.5,Set.of(),180,10,true);
            }
            case 515 -> {
                if (!failed) player.teleportTo(level,2.5,89,110.5,Set.of(),180,20,true);
            }
            case 535 -> {
                if (!failed) press(player,new BlockPos(2,89,108));
            }
            case 620 -> {
                check(level == server.overworld() && player.blockPosition().closerThan(origin, 2)
                    && !player.getPersistentData().contains("agartha_return"), "survival return");
                if (!failed) player.kill(level);
            }
            case 710 -> {
                check(respawned && player.isAlive() && level == server.overworld(), "respawn");
                if (failed) { done=true; break; }
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AgarthaItems.WHITE_MONSTER.get(), 2));
                player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(AgarthaItems.WHITE_MONSTER.get(), 2));
                for (InteractionHand hand : InteractionHand.values()) {
                    com.agartha.transition.AgarthaTransition.start(player,hand,player.getItemInHand(hand));
                }
                check(!com.agartha.transition.AgarthaTransition.travel(player,false),"duplicate refused");
                player.setItemInHand(InteractionHand.MAIN_HAND, player.getMainHandItem().copy());
            }
            case 721 -> {
                check(level == server.overworld() && player.getMainHandItem().getCount()==2
                    && player.getOffhandItem().getCount()==2 && !player.getPersistentData().contains("agartha_return"),
                    "hand swap abort");
                player.setGameMode(GameType.CREATIVE);
                com.agartha.transition.AgarthaTransition.start(player, InteractionHand.OFF_HAND, player.getOffhandItem());
            }
            case 805 -> {
                check(level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL) && player.getOffhandItem().getCount()==2,
                    "creative offhand");
                if (failed) { done=true; break; }
                player.teleportTo(level,-42.5,89,113.5,Set.of(),180,0,true);
            }
            case 880, 1020 -> {
                boolean west = tick == 880;
                int x = west ? -42 : 42;
                var center = new BlockPos(x,89,106);
                var residents = level.getEntitiesOfClass(com.agartha.worldgen.Resident.class,
                    new net.minecraft.world.phys.AABB(center).inflate(24));
                var expected = west ? com.agartha.worldgen.Resident.HEALER.get()
                    : com.agartha.worldgen.Resident.SEER.get();
                var npc = residents.stream().filter(r -> r.getType()==expected).findFirst();
                check(npc.isPresent(),west ? "healer generated" : "seer generated");
                if (npc.isPresent()) {
                    var target = npc.get();
                    player.teleportTo(level,target.getX(),target.getY(),target.getZ()+2.8,Set.of(),180,0,true);
                    target.interact(player,InteractionHand.MAIN_HAND,new net.minecraft.world.phys.Vec3(0,1,0));
                    check(player.hasEffect(west ? net.minecraft.world.effect.MobEffects.REGENERATION
                        : net.minecraft.world.effect.MobEffects.NIGHT_VISION),"resident blessing "+x);
                    var saved = player.getMainHandItem().copy();
                    if (west) {
                        player.setGameMode(GameType.SURVIVAL);
                        var berries = new ItemStack(net.minecraft.world.item.Items.SWEET_BERRIES,3);
                        player.setItemInHand(InteractionHand.MAIN_HAND,berries);
                        target.interact(player,InteractionHand.MAIN_HAND,new Vec3(0,1,0));
                        check(berries.getCount()==3 && count(player,net.minecraft.world.item.Items.HONEY_BOTTLE)==0,
                            "three berries refused");
                        berries.setCount(4);
                        target.interact(player,InteractionHand.MAIN_HAND,new Vec3(0,1,0));
                        check(berries.isEmpty() && count(player,net.minecraft.world.item.Items.HONEY_BOTTLE)==1,
                            "four berries exchanged");
                        player.setGameMode(GameType.CREATIVE);
                    } else {
                        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(net.minecraft.world.item.Items.AMETHYST_SHARD));
                        target.interact(player,InteractionHand.MAIN_HAND,new Vec3(0,1,0));
                        check(residents.stream().anyMatch(r -> r != target &&
                            r.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING)), "sight marks neighbour");
                    }
                    player.setItemInHand(InteractionHand.MAIN_HAND,saved);
                }
                if (west) {
                    var guide = residents.stream().filter(r -> r.getType()==com.agartha.worldgen.Resident.GUIDE.get()).findFirst();
                    check(guide.isPresent(),"guide generated");
                    guide.ifPresent(r -> r.interact(player,InteractionHand.MAIN_HAND,new net.minecraft.world.phys.Vec3(0,1,0)));
                    check(player.hasEffect(net.minecraft.world.effect.MobEffects.SPEED),"guide speed");
                    guide.ifPresent(r -> {
                        var saved=player.getMainHandItem().copy();
                        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(net.minecraft.world.item.Items.COMPASS));
                        r.interact(player,InteractionHand.MAIN_HAND,new Vec3(0,1,0));
                        check(true,"compass route invoked");
                        player.setItemInHand(InteractionHand.MAIN_HAND,saved);
                    });
                }
            }
            case 950 -> player.teleportTo(level,42.5,89,113.5,Set.of(),180,0,true);
            case 1090 -> player.teleportTo(level,3.5,89,1.5,Set.of(),155,0,true);
            case 1170 -> {
                check(level.getBlockState(new BlockPos(24,88,-15)).is(net.minecraft.world.level.block.Blocks.PACKED_ICE),
                    "frozen pool");
                check(level.getBlockState(new BlockPos(10,88,-15)).is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK),
                    "snow bank");
                player.teleportTo(level,2.5,92,152.5,Set.of(),0,0,true);
            }
            case 1230 -> press(player,new BlockPos(4,92,152));
            case 1320 -> {
                check(level == server.overworld() && !player.getPersistentData().contains("agartha_return"),
                    "second trip landing exit");
                check(!failed, "complete");
                if (failed) { done=true; break; }
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                check(com.agartha.transition.AgarthaTransition.travel(player,false), "creative sightseeing");
            }
            case 1380 -> {
                if (level.dimension().equals(AgarthaTeleport.AGARTHA_LEVEL))
                    player.teleportTo(level,0.5,89,60.5,Set.of(),180,0,true);
            }
            case 1430 -> player.teleportTo(level,0.5,89,-9.5,Set.of(),180,0,true);
            case 1480 -> player.teleportTo(level,0.5,92,190.5,Set.of(),180,0,true);
            case 1530 -> player.teleportTo(level,66.5,89,40.5,Set.of(),90,0,true);
            case 1580 -> player.teleportTo(level,0.5,89,30.5,Set.of(),-90,0,true);
            case 1630 -> player.teleportTo(level,0.5,89,10.5,Set.of(),50,0,true);
            case 1680 -> player.teleportTo(level,0.5,92,190.5,Set.of(),180,-38,true);
            case 1850 -> player.teleportTo(level,70.5,89,130.5,Set.of(),180,0,true);
            case 1950 -> player.teleportTo(level,-70.5,89,130.5,Set.of(),180,0,true);
            case 2000 -> {
                check(!household(level,-70).isEmpty(),"west house resident");
                player.teleportTo(level,57.5,89,51.5,Set.of(),180,0,true);
            }
            case 2080 -> {
                check(!failed, "sightseeing complete");
                stairs(level);
                homes(level);
                savedMain = player.getMainHandItem().copy();
                savedOff = player.getOffhandItem().copy();
                player.teleportTo(level,70.5,89,130.5,Set.of(),180,0,true);
            }
            case 2140 -> {
                var residents=household(level,70);
                check(!residents.isEmpty(), "east house resident");
                var target=residents.stream().findFirst();
                if (target.isPresent()) {
                    player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(net.minecraft.world.item.Items.EMERALD));
                    var resident=target.get();
                    player.teleportTo(level,resident.getX(),resident.getY(),resident.getZ()+2.5,Set.of(),180,0,true);
                    resident.interact(player,InteractionHand.MAIN_HAND,new Vec3(0,1,0));
                    check(player.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu, "merchant menu");
                    if (player.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu menu) {
                        var offers=menu.getOffers();
                        check(offers.size()>=3,"merchant offers");
                        if (!offers.isEmpty()) {
                            var first=offers.getFirst();
                            int berries=count(player,net.minecraft.world.item.Items.SWEET_BERRIES);
                            menu.getSlot(0).set(new ItemStack(net.minecraft.world.item.Items.SNOWBALL,8));
                            menu.quickMoveStack(player,2);
                            check(first.getUses()==1 && menu.getSlot(0).getItem().isEmpty()
                                && count(player,net.minecraft.world.item.Items.SWEET_BERRIES)==berries+4,
                                "market payment and berries");
                        }
                    }
                    check(criterion(player,"market","trade"),"market trade");
                    player.closeContainer();
                }
                player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                player.teleportTo(level,56.5,89,50.5,Set.of(),180,0,true);
            }
            case 2200 -> {
                var pos=new BlockPos(56,89,48);
                check(level.getBlockState(pos).is(Blocks.SEA_LANTERN),"east lamp block");
                press(player,pos);
                check(criterion(player,"lamps","east"),"east lamp");
                player.teleportTo(level,-40.5,89,50.5,Set.of(),180,0,true);
            }
            case 2260 -> {
                var pos=new BlockPos(-40,89,48);
                check(level.getBlockState(pos).is(Blocks.SEA_LANTERN),"west lamp block");
                press(player,pos);
                check(criterion(player,"lamps","west"),"west lamp");
                player.teleportTo(level,-40.5,89,108.5,Set.of(),180,0,true);
            }
            case 2320 -> {
                var healer=level.getEntitiesOfClass(com.agartha.worldgen.Resident.class,
                    new net.minecraft.world.phys.AABB(new BlockPos(-40,89,106)).inflate(18)).stream()
                    .filter(r -> r.getType()==com.agartha.worldgen.Resident.HEALER.get()).findFirst();
                check(healer.isPresent(),"feast healer");
                if (healer.isPresent()) {
                    var resident=healer.get();
                    player.setGameMode(GameType.SURVIVAL);
                    var honey=new ItemStack(net.minecraft.world.item.Items.HONEY_BOTTLE,2);
                    player.setItemInHand(InteractionHand.MAIN_HAND,honey);
                    player.teleportTo(level,resident.getX(),resident.getY(),resident.getZ()+2.5,Set.of(),180,0,true);
                    resident.interact(player,InteractionHand.MAIN_HAND,new Vec3(0,1,0));
                    check(criterion(player,"feast","gift") && honey.getCount()==1,"feast gift");
                    resident.interact(player,InteractionHand.MAIN_HAND,new Vec3(0,1,0));
                    check(honey.getCount()==1,"feast no repeat cost");
                    player.setGameMode(GameType.CREATIVE);
                }
                player.setItemInHand(InteractionHand.MAIN_HAND,savedMain);
                player.setItemInHand(InteractionHand.OFF_HAND,savedOff);
            }
            case 2380 -> player.teleportTo(level,-2.5,92,158.5,Set.of(),180,0,true);
            case 2420 -> {
                press(player,new BlockPos(-3,93,156));
                player.teleportTo(level,5.5,92,137.5,Set.of(),180,0,true);
            }
            case 2460 -> {
                press(player,new BlockPos(5,93,135));
                player.teleportTo(level,8.5,89,98.5,Set.of(),180,0,true);
            }
            case 2500 -> {
                press(player,new BlockPos(8,90,96));
                player.teleportTo(level,-4.5,89,222.5,Set.of(),180,0,true);
            }
            case 2540 -> {
                press(player,new BlockPos(-5,90,220));
                check(com.agartha.worldgen.Archive.read(player)==4,"archive records");
            }
            case 2600 -> player.teleportTo(level,70.5,89,106.5,Set.of(),0,0,true);
            case 2620 -> {
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack(),"agartha quests");
                check(criterion(player,"feast","gift") && com.agartha.worldgen.Archive.read(player)==4,
                    "journal prerequisites");
            }
            case 2680 -> player.teleportTo(level,-12.5,89,32.5,Set.of(),180,0,true);
            case 2740 -> {
                press(player,new BlockPos(-13,89,30));
                check(criterion(player,"beacons","west"),"west beacon");
                player.teleportTo(level,13.5,89,32.5,Set.of(),180,0,true);
            }
            case 2780 -> {
                press(player,new BlockPos(13,89,30));
                check(criterion(player,"beacons","east"),"east beacon");
                beforePrize=count(player,net.minecraft.world.item.Items.ELYTRA);
                player.teleportTo(level,5.5,92,150.5,Set.of(),180,0,true);
            }
            case 2820 -> {
                press(player,new BlockPos(5,93,148));
                check(criterion(player,"beacons","crown"),"crown beacon");
                check(count(player,net.minecraft.world.item.Items.ELYTRA)==beforePrize+1,"elytra reward");
            }
            case 2850 -> {
                press(player,new BlockPos(5,93,148));
                check(count(player,net.minecraft.world.item.Items.ELYTRA)==beforePrize+1,"no duplicate elytra");
                check(player.hasEffect(net.minecraft.world.effect.MobEffects.HASTE),"trail blessing");
            }
            case 2870 -> {
                check(!failed, "trail complete");
                done = true;
            }
        }
    }
}









