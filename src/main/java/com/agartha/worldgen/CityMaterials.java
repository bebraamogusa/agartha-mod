package com.agartha.worldgen;

import com.agartha.registry.AgarthaBlocks;
import com.agartha.registry.DecorBlocks;
import com.agartha.registry.FrontierBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The third serialized city palette; only construction writes are mapped.
 * Native chairs/workstations, functional lamps and puzzle markers remain intact.
 * Palette 0/1 pieces deliberately do not call this class. */
final class CityMaterials {
    private CityMaterials() {}
    static BlockState architectural(BlockState s,int x,int y,int z) {
        // Both Hearth lamps are physical quest witnesses, including the gold base.
        if(z==48&&(x==56||x==-40)&&(y==88||y==89))return s;
        // Exact old crown beacon ID is independently checked by QuestState.
        if(x==5&&y==93&&z==148&&s.is(Blocks.OCHRE_FROGLIGHT))return s;
        var b=s.getBlock();
        if(s.isAir()||b==Blocks.SNOW||b==Blocks.SNOW_BLOCK)return s;
        if(b==Blocks.QUARTZ_BRICKS) return AgarthaBlocks.BRICKS.get().defaultBlockState();
        if(b==Blocks.SMOOTH_QUARTZ) return AgarthaBlocks.POLISHED_MARBLE.get().defaultBlockState();
        if(b==Blocks.CHISELED_QUARTZ_BLOCK) return AgarthaBlocks.CHISELED_MARBLE.get().defaultBlockState();
        // Gold is a small ornamental seam, no longer a bulk precious-metal resource.
        if(b==Blocks.GOLD_BLOCK) return AgarthaBlocks.GILDED_MARBLE.get().defaultBlockState();
        if(b==Blocks.QUARTZ_STAIRS) return stair(s,AgarthaBlocks.MARBLE_STAIRS.get().defaultBlockState());
        if(b==Blocks.DARK_OAK_STAIRS) return stair(s,DecorBlocks.SILVER_STAIRS.get().defaultBlockState());
        // North monumental friezes and south heated structures differ from
        // the colder eastern pavilions and darker gothic tower material.
        if(b==Blocks.TUFF_BRICKS) return (z<0?DecorBlocks.SOLAR_MARBLE:DecorBlocks.FROSTED_MARBLE).full().get().defaultBlockState();
        if(b==Blocks.DEEPSLATE_TILES) return DecorBlocks.DEEP_BRICKS.full().get().defaultBlockState();
        if(b==Blocks.DEEPSLATE||b==Blocks.BLACKSTONE) return DecorBlocks.LUNAR_BASALT.get().defaultBlockState();
        if(b==Blocks.POLISHED_DEEPSLATE) return DecorBlocks.DEEP_BRICKS.full().get().defaultBlockState();
        if(b==Blocks.POLISHED_BLACKSTONE) return AgarthaBlocks.ROOF_TILES.get().defaultBlockState();
        if(b==Blocks.PACKED_ICE||b==Blocks.BLUE_ICE) return FrontierBlocks.ETERNAL_ICE.get().defaultBlockState();
        if(b==Blocks.LIGHT_BLUE_STAINED_GLASS) return AgarthaBlocks.POLAR_GLASS.get().defaultBlockState();
        if(b==Blocks.YELLOW_STAINED_GLASS) return DecorBlocks.AURORITE_GLASS.get().defaultBlockState();
        if(b==Blocks.SEA_LANTERN) return (z<0?DecorBlocks.SOLAR_LIGHT:DecorBlocks.GLACIAL_LIGHT).get().defaultBlockState();
        if(b==Blocks.OCHRE_FROGLIGHT) return DecorBlocks.SOLAR_LIGHT.get().defaultBlockState();
        if(b==Blocks.LANTERN) return AgarthaBlocks.LANTERN.get().defaultBlockState()
            .setValue(net.minecraft.world.level.block.LanternBlock.HANGING,s.getValue(net.minecraft.world.level.block.LanternBlock.HANGING))
            .setValue(net.minecraft.world.level.block.LanternBlock.WATERLOGGED,s.getValue(net.minecraft.world.level.block.LanternBlock.WATERLOGGED));
        if(b==Blocks.STRIPPED_SPRUCE_LOG) return FrontierBlocks.SILVER_SPRUCE_LOG.get().defaultBlockState()
            .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,s.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS));
        if(b==Blocks.SPRUCE_PLANKS) return DecorBlocks.SILVER_PLANKS.get().defaultBlockState();
        if(b==Blocks.CUT_COPPER) return DecorBlocks.BRONZE_TILES.full().get().defaultBlockState();
        if(b==Blocks.OXIDIZED_CUT_COPPER||b==Blocks.DARK_PRISMARINE) return AgarthaBlocks.ROOF_TILES.get().defaultBlockState();
        if(b==Blocks.PRISMARINE_BRICKS) return DecorBlocks.FROSTED_MARBLE.full().get().defaultBlockState();
        if(b==Blocks.AMETHYST_BLOCK) return AgarthaBlocks.AURORITE.get().defaultBlockState();
        // Snow cover, carpet, real furniture, end rods and plants have their
        // original support/interaction/render semantics and are not masonry.
        return s;
    }
    private static BlockState stair(BlockState from,BlockState to) {
        return to.setValue(StairBlock.FACING,from.getValue(StairBlock.FACING))
            .setValue(StairBlock.HALF,from.getValue(StairBlock.HALF))
            .setValue(StairBlock.SHAPE,from.getValue(StairBlock.SHAPE))
            .setValue(StairBlock.WATERLOGGED,from.getValue(StairBlock.WATERLOGGED));
    }
}
