package com.agartha.registry;

import com.agartha.Agartha;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A complete searchable creative catalogue; existing vanilla-category entries are preserved. */
public final class AgarthaCreativeTab {
    private static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,Agartha.MODID);
    public static final DeferredHolder<CreativeModeTab,CreativeModeTab> TAB=TABS.register("agartha",()->CreativeModeTab.builder()
        .title(Component.translatable("itemGroup.agartha.agartha"))
        .icon(()->new ItemStack(AgarthaItems.WHITE_MONSTER.get()))
        .withSearchBar()
        .displayItems((parameters,output)->{for(Item item:orderedItems())if(item.isEnabled(parameters.enabledFeatures()))output.accept(item);})
        .build());

    // Explicit, stable player-facing category order for the stable registered Item ID families.
    private static final List<String> ORDER=List.of(
        // Entrance, drink and currency
        "white_monster", "agarthan_coin",
        // Natural materials, ores and plants
        "solarite_ore", "aurorite_ore", "aurorite", "eternal_ice",
        "star_sand", "cloud_stone", "silver_spruce_log", "silver_spruce_leaves",
        "silver_spruce_sapling", "polar_moss", "dawn_flower", "ice_lotus",
        "crystal_cluster",
        // Citadel architecture
        "agarthan_marble", "agarthan_marble_stairs", "agarthan_marble_slab", "agarthan_marble_wall",
        "polished_agarthan_marble", "polished_agarthan_marble_stairs", "polished_agarthan_marble_slab", "polished_agarthan_marble_wall",
        "chiseled_agarthan_marble", "agarthan_bricks", "agarthan_brick_stairs", "agarthan_brick_slab",
        "agarthan_brick_wall", "gilded_agarthan_marble", "gilded_agarthan_marble_stairs", "gilded_agarthan_marble_slab",
        "gilded_agarthan_marble_wall", "solar_column_base", "solar_column", "solar_column_capital",
        "celestial_roof_tiles", "celestial_roof_stairs", "celestial_roof_slab", "runic_tile",
        "star_mosaic", "polar_glass", "polar_glass_pane", "ancient_bronze",
        "agarthan_lantern",
        // Civic full-block lights, dark foundation and native silver timber
        "solar_light", "glacial_light", "lunar_light", "lunar_basalt",
        "silver_spruce_planks", "silver_spruce_stairs", "silver_spruce_slab",
        // Decorative architecture
        "solar_marble_tiles", "solar_marble_tile_stairs", "solar_marble_tile_slab", "solar_marble_tile_wall",
        "frosted_marble_tiles", "frosted_marble_tile_stairs", "frosted_marble_tile_slab", "frosted_marble_tile_wall",
        "deep_agarthan_bricks", "deep_agarthan_brick_stairs", "deep_agarthan_brick_slab", "deep_agarthan_brick_wall",
        "ancient_bronze_tiles", "ancient_bronze_tile_stairs", "ancient_bronze_tile_slab", "ancient_bronze_tile_wall",
        "bronze_pillar", "bronze_grille", "carved_frieze", "carved_frieze_slab",
        "aurorite_glass", "aurorite_glass_pane", "sun_mosaic", "moon_mosaic",
        "aurora_mosaic", "aurora_cage_lantern", "sun_cage_lantern",
        // Crafting components and machines
        "raw_solarite", "solarite_ingot", "aurorite_shard", "star_dust",
        "crystal_heart", "aurora_essence", "solar_alloy", "sun_forge",
        "resonator", "altar_of_aurora", "solar_clock",
        // Weapons and armor
        "dawn_blade", "polar_star_spear", "aurora_bow", "helion_hammer",
        "aurorite_staff", "twilight_dagger", "solar_disk_shield", "polar_helmet",
        "polar_chestplate", "polar_leggings", "polar_boots", "solarite_helmet",
        "solarite_chestplate", "solarite_leggings", "solarite_boots", "aurorite_helmet",
        "aurorite_chestplate", "aurorite_leggings", "aurorite_boots", "guardian_helmet",
        "guardian_chestplate", "guardian_leggings", "guardian_boots", "astral_helmet",
        "astral_chestplate", "astral_leggings", "astral_boots",
        // Artifacts and boss rewards
        "pocket_sun", "return_ring", "polar_star_amulet", "hourglass_of_eternity",
        "seers_eye", "aurora_cloak", "sun_heart", "winter_fang",
        "astral_core", "sun_crown", "winter_oath"
    );
    private AgarthaCreativeTab() {}
    public static void register(IEventBus modBus){TABS.register(modBus);}

    /** Resolve at tab-content build time, after registration; include any future Agartha Item IDs once. */
    public static List<Item> orderedItems(){
        LinkedHashSet<Item> seen=new LinkedHashSet<>();
        for(String path:ORDER){
            Identifier id=Identifier.fromNamespaceAndPath(Agartha.MODID,path);
            Item item=BuiltInRegistries.ITEM.getValue(id);
            if(item!=Items.AIR&&id.equals(BuiltInRegistries.ITEM.getKey(item)))seen.add(item);
        }
        BuiltInRegistries.ITEM.entrySet().stream()
            .filter(entry->Agartha.MODID.equals(entry.getKey().identifier().getNamespace()))
            .sorted(Comparator.comparing(entry->entry.getKey().identifier().getPath()))
            .map(java.util.Map.Entry::getValue).filter(item->item!=Items.AIR).forEach(seen::add);
        return List.copyOf(seen);
    }
}
