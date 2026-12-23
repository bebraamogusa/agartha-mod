package com.agartha.energy;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class SunForgeBlock extends EnergyMachineBlock {
    public static final MapCodec<SunForgeBlock> CODEC=simpleCodec(SunForgeBlock::new);
    public SunForgeBlock(BlockBehaviour.Properties properties){super(properties);}
    @Override public MapCodec<SunForgeBlock> codec(){return CODEC;}

    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,
                                                    InteractionHand hand,BlockHitResult hit){
        if(player.isShiftKeyDown())return InteractionResult.PASS;
        if(stack.is(AgarthaMachines.RAW_SOLARITE.get()))
            return convert(stack,level,pos,player,hand,AgarthaMachines.SOLARITE_INGOT.get(),1);
        if(stack.is(AgarthaMachines.SOLARITE_INGOT.get()))
            return convert(stack,level,pos,player,hand,AgarthaMachines.SOLAR_ALLOY.get(),2);
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }
    @Override protected String hint(){return "message.agartha.energy.forge_hint";}
}
