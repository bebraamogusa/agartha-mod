package com.agartha.item;

import com.agartha.transition.AgarthaTransition;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class WhiteMonsterItem extends Item {
    public WhiteMonsterItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!AgarthaTransition.canDrink(player)) {
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack itemStack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            AgarthaTransition.start(player, player.getUsedItemHand(), itemStack);
        }
        return itemStack;
    }

    public void commit(ItemStack stack, ServerPlayer player) {
        super.finishUsingItem(stack, player.level(), player);
    }
}
