package com.agartha.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

abstract class EnergyMachineBlock extends HorizontalDirectionalBlock {
    EnergyMachineBlock(BlockBehaviour.Properties properties){
        super(properties);registerDefaultState(defaultBlockState().setValue(FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
    }

    protected final InteractionResult convert(ItemStack stack,Level level,BlockPos pos,Player player,
                                              InteractionHand hand,Item output,int cost){
        if(level instanceof ServerLevel server){
            if(!server.mayInteract(player,pos))return InteractionResult.FAIL;
            if(!pay(server,pos,player,cost))return InteractionResult.SUCCESS_SERVER;
            ItemStack result=ItemUtils.createFilledResult(stack,player,new ItemStack(output));
            player.setItemInHand(hand,result);
            finish(server,pos,player,cost);
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    protected final boolean pay(ServerLevel level,BlockPos pos,Player player,int cost){
        if(!AuroraEnergy.spend(level,pos,cost)){
            player.sendOverlayMessage(Component.translatable("message.agartha.energy.need",cost,AuroraEnergy.available(level,pos)));
            return false;
        }
        return true;
    }

    protected final void finish(ServerLevel server,BlockPos pos,Player player,int cost){
        server.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,0.7F,1.1F);
        player.sendOverlayMessage(Component.translatable("message.agartha.energy.work",cost));
    }

    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level instanceof ServerLevel server){
            player.sendOverlayMessage(Component.translatable(hint(),AuroraEnergy.available(server,pos)));
        }
        return InteractionResult.SUCCESS_SERVER.withoutItem();
    }
    protected abstract String hint();
}
