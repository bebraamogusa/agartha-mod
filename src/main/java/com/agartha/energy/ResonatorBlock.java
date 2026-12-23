package com.agartha.energy;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class ResonatorBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ResonatorBlock> CODEC=simpleCodec(ResonatorBlock::new);
    public static final IntegerProperty CHARGE=IntegerProperty.create("charge",0,AuroraEnergy.CAPACITY);
    public ResonatorBlock(BlockBehaviour.Properties properties){
        super(properties);registerDefaultState(defaultBlockState().setValue(FACING,Direction.NORTH).setValue(CHARGE,0));
    }
    @Override public MapCodec<ResonatorBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,CHARGE);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,
                                                    InteractionHand hand,BlockHitResult hit){
        if(!stack.is(AgarthaMachines.AURORITE_SHARD.get()) || player.isShiftKeyDown())return InteractionResult.TRY_WITH_EMPTY_HAND;
        if(level instanceof ServerLevel server){
            if(!server.mayInteract(player,pos))return InteractionResult.FAIL;
            if(AuroraEnergy.fuel(server,pos)){
                stack.consume(1,player);
                server.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,0.65F,0.9F);
                player.sendOverlayMessage(Component.translatable("message.agartha.energy.charge",AuroraEnergy.charge(server,pos),AuroraEnergy.CAPACITY));
            }else player.sendOverlayMessage(Component.translatable("message.agartha.energy.fuel_full"));
        }
        return InteractionResult.SUCCESS_SERVER;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level instanceof ServerLevel server){
            if(!server.mayInteract(player,pos))return InteractionResult.FAIL;
            if(player.isShiftKeyDown()&&player.getMainHandItem().isEmpty()&&player.getOffhandItem().isEmpty()){
                if(AuroraEnergy.transfer(server,pos)){
                    server.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,0.5F,1.3F);
                    player.sendOverlayMessage(Component.translatable("message.agartha.energy.transfer",AuroraEnergy.charge(server,pos)));
                }else player.sendOverlayMessage(Component.translatable("message.agartha.energy.transfer_failed"));
            }else player.sendOverlayMessage(Component.translatable("message.agartha.energy.charge",AuroraEnergy.charge(server,pos),AuroraEnergy.CAPACITY));
        }
        return InteractionResult.SUCCESS_SERVER.withoutItem();
    }
}
