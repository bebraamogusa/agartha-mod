package com.agartha.registry;

import com.agartha.Agartha;
import com.agartha.item.WhiteMonsterItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.component.Consumables;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AgarthaItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Agartha.MODID);

    public static final DeferredItem<WhiteMonsterItem> WHITE_MONSTER = ITEMS.registerItem(
        "white_monster",
        WhiteMonsterItem::new,
        properties -> properties.component(DataComponents.CONSUMABLE, Consumables.DEFAULT_DRINK)
    );

    public static final DeferredItem<BlockItem> MARBLE = ITEMS.registerSimpleBlockItem(
        "agarthan_marble", AgarthaBlocks.MARBLE
    );
    public static final DeferredItem<BlockItem> MARBLE_STAIRS = ITEMS.registerSimpleBlockItem(
        "agarthan_marble_stairs", AgarthaBlocks.MARBLE_STAIRS
    );
    public static final DeferredItem<BlockItem> MARBLE_SLAB = ITEMS.registerSimpleBlockItem(
        "agarthan_marble_slab", AgarthaBlocks.MARBLE_SLAB
    );
    public static final DeferredItem<BlockItem> MARBLE_WALL = ITEMS.registerSimpleBlockItem(
        "agarthan_marble_wall", AgarthaBlocks.MARBLE_WALL
    );

    public static final DeferredItem<BlockItem> POLISHED_MARBLE = ITEMS.registerSimpleBlockItem("polished_agarthan_marble", AgarthaBlocks.POLISHED_MARBLE);
    public static final DeferredItem<BlockItem> POLISHED_MARBLE_STAIRS = ITEMS.registerSimpleBlockItem("polished_agarthan_marble_stairs", AgarthaBlocks.POLISHED_MARBLE_STAIRS);
    public static final DeferredItem<BlockItem> POLISHED_MARBLE_SLAB = ITEMS.registerSimpleBlockItem("polished_agarthan_marble_slab", AgarthaBlocks.POLISHED_MARBLE_SLAB);
    public static final DeferredItem<BlockItem> POLISHED_MARBLE_WALL = ITEMS.registerSimpleBlockItem("polished_agarthan_marble_wall", AgarthaBlocks.POLISHED_MARBLE_WALL);
    public static final DeferredItem<BlockItem> BRICKS = ITEMS.registerSimpleBlockItem("agarthan_bricks", AgarthaBlocks.BRICKS);
    public static final DeferredItem<BlockItem> BRICKS_STAIRS = ITEMS.registerSimpleBlockItem("agarthan_brick_stairs", AgarthaBlocks.BRICKS_STAIRS);
    public static final DeferredItem<BlockItem> BRICKS_SLAB = ITEMS.registerSimpleBlockItem("agarthan_brick_slab", AgarthaBlocks.BRICKS_SLAB);
    public static final DeferredItem<BlockItem> BRICKS_WALL = ITEMS.registerSimpleBlockItem("agarthan_brick_wall", AgarthaBlocks.BRICKS_WALL);
    public static final DeferredItem<BlockItem> GILDED_MARBLE = ITEMS.registerSimpleBlockItem("gilded_agarthan_marble", AgarthaBlocks.GILDED_MARBLE);
    public static final DeferredItem<BlockItem> GILDED_MARBLE_STAIRS = ITEMS.registerSimpleBlockItem("gilded_agarthan_marble_stairs", AgarthaBlocks.GILDED_MARBLE_STAIRS);
    public static final DeferredItem<BlockItem> GILDED_MARBLE_SLAB = ITEMS.registerSimpleBlockItem("gilded_agarthan_marble_slab", AgarthaBlocks.GILDED_MARBLE_SLAB);
    public static final DeferredItem<BlockItem> GILDED_MARBLE_WALL = ITEMS.registerSimpleBlockItem("gilded_agarthan_marble_wall", AgarthaBlocks.GILDED_MARBLE_WALL);
    public static final DeferredItem<BlockItem> ROOF_TILES = ITEMS.registerSimpleBlockItem("celestial_roof_tiles", AgarthaBlocks.ROOF_TILES);
    public static final DeferredItem<BlockItem> ROOF_TILES_STAIRS = ITEMS.registerSimpleBlockItem("celestial_roof_stairs", AgarthaBlocks.ROOF_TILES_STAIRS);
    public static final DeferredItem<BlockItem> ROOF_TILES_SLAB = ITEMS.registerSimpleBlockItem("celestial_roof_slab", AgarthaBlocks.ROOF_TILES_SLAB);
    public static final DeferredItem<BlockItem> CHISELED_MARBLE = ITEMS.registerSimpleBlockItem("chiseled_agarthan_marble", AgarthaBlocks.CHISELED_MARBLE);
    public static final DeferredItem<BlockItem> SOLAR_COLUMN = ITEMS.registerSimpleBlockItem("solar_column", AgarthaBlocks.SOLAR_COLUMN);
    public static final DeferredItem<BlockItem> SOLAR_COLUMN_BASE = ITEMS.registerSimpleBlockItem("solar_column_base", AgarthaBlocks.SOLAR_COLUMN_BASE);
    public static final DeferredItem<BlockItem> SOLAR_COLUMN_CAPITAL = ITEMS.registerSimpleBlockItem("solar_column_capital", AgarthaBlocks.SOLAR_COLUMN_CAPITAL);
    public static final DeferredItem<BlockItem> RUNIC_TILE = ITEMS.registerSimpleBlockItem("runic_tile", AgarthaBlocks.RUNIC_TILE);
    public static final DeferredItem<BlockItem> POLAR_GLASS = ITEMS.registerSimpleBlockItem("polar_glass", AgarthaBlocks.POLAR_GLASS);
    public static final DeferredItem<BlockItem> POLAR_GLASS_PANE = ITEMS.registerSimpleBlockItem("polar_glass_pane", AgarthaBlocks.POLAR_GLASS_PANE);
    public static final DeferredItem<BlockItem> STAR_MOSAIC = ITEMS.registerSimpleBlockItem("star_mosaic", AgarthaBlocks.STAR_MOSAIC);
    public static final DeferredItem<BlockItem> ANCIENT_BRONZE = ITEMS.registerSimpleBlockItem("ancient_bronze", AgarthaBlocks.ANCIENT_BRONZE);
    public static final DeferredItem<BlockItem> LANTERN = ITEMS.registerSimpleBlockItem("agarthan_lantern", AgarthaBlocks.LANTERN);
    public static final DeferredItem<BlockItem> AURORITE = ITEMS.registerSimpleBlockItem("aurorite", AgarthaBlocks.AURORITE);

    public static final DeferredItem<Item> AGARTHAN_COIN = ITEMS.registerSimpleItem("agarthan_coin");

    private AgarthaItems() {
    }

    public static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(AGARTHAN_COIN.get());
        }
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(WHITE_MONSTER.get());
        }
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(MARBLE.get());
            event.accept(MARBLE_STAIRS.get());
            event.accept(MARBLE_SLAB.get());
            event.accept(MARBLE_WALL.get());
            event.accept(POLISHED_MARBLE.get());
            event.accept(POLISHED_MARBLE_STAIRS.get());
            event.accept(POLISHED_MARBLE_SLAB.get());
            event.accept(POLISHED_MARBLE_WALL.get());
            event.accept(BRICKS.get());
            event.accept(BRICKS_STAIRS.get());
            event.accept(BRICKS_SLAB.get());
            event.accept(BRICKS_WALL.get());
            event.accept(GILDED_MARBLE.get());
            event.accept(GILDED_MARBLE_STAIRS.get());
            event.accept(GILDED_MARBLE_SLAB.get());
            event.accept(GILDED_MARBLE_WALL.get());
            event.accept(ROOF_TILES.get());
            event.accept(ROOF_TILES_STAIRS.get());
            event.accept(ROOF_TILES_SLAB.get());
            event.accept(CHISELED_MARBLE.get());
            event.accept(SOLAR_COLUMN.get());
            event.accept(SOLAR_COLUMN_BASE.get());
            event.accept(SOLAR_COLUMN_CAPITAL.get());
            event.accept(RUNIC_TILE.get());
            event.accept(POLAR_GLASS.get());
            event.accept(POLAR_GLASS_PANE.get());
            event.accept(STAR_MOSAIC.get());
            event.accept(ANCIENT_BRONZE.get());
            event.accept(LANTERN.get());
            event.accept(AURORITE.get());
        }
    }
}
