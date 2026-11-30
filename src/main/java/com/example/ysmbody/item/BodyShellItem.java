package com.example.ysmbody.item;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class BodyShellItem extends Item {
    public BodyShellItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (BodyLogicHandler.isBindingCurseEnabled(serverPlayer) && serverPlayer.getData(YsmBodyMod.PLAYER_BODY).hasBody()) {
                serverPlayer.displayClientMessage(Component.translatable("message.ysmbody.binding_locked").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            }
            ItemStack returnedOldBody = BodyLogicHandler.equipFromHand(serverPlayer, hand, stack);
            player.setItemInHand(hand, returnedOldBody);
            return InteractionResultHolder.success(returnedOldBody);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BodyContents contents = stack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents != null) {
            tooltip.add(Component.translatable("tooltip.ysmbody.model", contents.modelDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.translatable("tooltip.ysmbody.buyer", contents.buyerName()).withStyle(ChatFormatting.GOLD));
            if (!contents.customName().isBlank()) {
                tooltip.add(Component.translatable("tooltip.ysmbody.custom_name", contents.customName()).withStyle(ChatFormatting.AQUA));
            }
            long itemCount = contents.storedSlots().stream().filter(s -> !s.isEmpty()).count();
            tooltip.add(Component.translatable("tooltip.ysmbody.stored_count", itemCount).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.ysmbody.equip_hint").withStyle(ChatFormatting.GREEN));
        }
    }
}
