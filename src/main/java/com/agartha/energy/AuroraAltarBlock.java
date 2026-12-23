package com.agartha.energy;

import com.agartha.gear.AgarthaGear;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class AuroraAltarBlock extends EnergyMachineBlock {
    public static final MapCodec<AuroraAltarBlock> CODEC=simpleCodec(AuroraAltarBlock::new);
    public AuroraAltarBlock(BlockBehaviour.Properties properties){super(properties);}
    @Override public MapCodec<AuroraAltarBlock> codec(){return CODEC;}

    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,
                                                    InteractionHand hand,BlockHitResult hit){
        if(player.isShiftKeyDown())return InteractionResult.PASS;
        if(stack.is(AgarthaMachines.STAR_DUST.get()))
            return convert(stack,level,pos,player,hand,AgarthaMachines.AURORA_ESSENCE.get(),2);
        if(stack.is(AgarthaMachines.AURORITE_SHARD.get()))
            return convert(stack,level,pos,player,hand,AgarthaMachines.CRYSTAL_HEART.get(),3);
        if(AgarthaGear.isAuroraUpgradeable(stack))return upgrade(stack,level,pos,player,hand);
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    private InteractionResult upgrade(ItemStack stack,Level level,BlockPos pos,Player player,InteractionHand hand){
        if(level instanceof ServerLevel server){
            if(!server.mayInteract(player,pos))return InteractionResult.FAIL;
            ItemStack result=AgarthaGear.auroraUpgrade(stack);
            if(result.isEmpty()||result.getCount()!=stack.getCount()||result.getItem()!=stack.getItem())
                return InteractionResult.FAIL;
            Inventory inventory=player.getInventory();
            int slot=-1;
            for(int i=0;i<inventory.getContainerSize();i++)
                if(inventory.getItem(i).is(AgarthaMachines.AURORA_ESSENCE.get())){slot=i;break;}
            if(slot<0 && !player.hasInfiniteMaterials()){
                player.sendOverlayMessage(Component.translatable("message.agartha.energy.need_essence"));
                return InteractionResult.SUCCESS_SERVER;
            }
            if(!pay(server,pos,player,3))return InteractionResult.SUCCESS_SERVER;
            if(!player.hasInfiniteMaterials())inventory.removeItem(slot,1);
            // Replace the same one stack; never add a copy of the equipment to inventory.
            player.setItemInHand(hand,result);
            finish(server,pos,player,3);
        }
        return InteractionResult.SUCCESS_SERVER;
    }
    @Override protected String hint(){return "message.agartha.energy.altar_hint";}
}
