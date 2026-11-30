package com.example.ysmbody.network;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.client.ClientPacketHandler;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.ShopSavedData;
import com.example.ysmbody.menu.BodyShellMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class NetworkHandler {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToClient(
                SyncBodyStatePayload.TYPE,
                SyncBodyStatePayload.STREAM_CODEC,
                ClientPacketHandler::handleSyncBodyState
        );

        registrar.playToClient(
                OpenShopPayload.TYPE,
                OpenShopPayload.STREAM_CODEC,
                ClientPacketHandler::handleOpenShop
        );

        registrar.playToServer(
                RequestShopPayload.TYPE,
                RequestShopPayload.STREAM_CODEC,
                NetworkHandler::handleRequestShop
        );

        registrar.playToServer(
                PurchaseBodyPayload.TYPE,
                PurchaseBodyPayload.STREAM_CODEC,
                NetworkHandler::handlePurchaseBody
        );

        registrar.playToServer(
                OpenBodyMenuPayload.TYPE,
                OpenBodyMenuPayload.STREAM_CODEC,
                NetworkHandler::handleOpenBodyMenu
        );
    }

    private static void handleRequestShop(RequestShopPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                ShopSavedData shop = ShopSavedData.get(player.serverLevel());
                PacketDistributor.sendToPlayer(player, new OpenShopPayload(
                        shop.getCurrentPrice(),
                        shop.getPurchasedOwners()
                ));
            }
        });
    }

    private static void handlePurchaseBody(PurchaseBodyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ShopSavedData shop = ShopSavedData.get(player.serverLevel());

            if (shop.isPurchased(payload.modelId())) {
                player.displayClientMessage(Component.translatable("message.ysmbody.already_purchased", shop.getOwner(payload.modelId())).withStyle(ChatFormatting.RED), true);
                return;
            }

            int price = shop.getCurrentPrice();
            Inventory inv = player.getInventory();
            int emeraldCount = 0;
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack s = inv.getItem(i);
                if (s.is(Items.EMERALD)) {
                    emeraldCount += s.getCount();
                }
            }

            if (emeraldCount < price) {
                player.displayClientMessage(Component.translatable("message.ysmbody.not_enough_emeralds", price).withStyle(ChatFormatting.RED), true);
                return;
            }

            if (shop.tryPurchase(payload.modelId(), player.getGameProfile().getName())) {
                // Deduct emeralds
                int remaining = price;
                for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
                    ItemStack s = inv.getItem(i);
                    if (s.is(Items.EMERALD)) {
                        int take = Math.min(remaining, s.getCount());
                        s.shrink(take);
                        remaining -= take;
                    }
                }

                ItemStack newBody = new ItemStack(YsmBodyMod.BODY_SHELL.get());
                BodyContents contents = BodyContents.createFresh(
                        payload.modelId(),
                        payload.modelDisplayName(),
                        player.getGameProfile().getName()
                );
                newBody.set(YsmBodyMod.BODY_CONTENTS.get(), contents);
                newBody.set(DataComponents.CUSTOM_NAME, Component.literal(payload.modelDisplayName() + " (" + player.getGameProfile().getName() + ")").withStyle(ChatFormatting.LIGHT_PURPLE));

                inv.placeItemBackInInventory(newBody);
                player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.2F);
                player.displayClientMessage(Component.translatable("message.ysmbody.purchase_success", payload.modelDisplayName()).withStyle(ChatFormatting.GREEN), true);

                // Refresh shop UI
                PacketDistributor.sendToPlayer(player, new OpenShopPayload(
                        shop.getCurrentPrice(),
                        shop.getPurchasedOwners()
                ));
            }
        });
    }

    private static void handleOpenBodyMenu(OpenBodyMenuPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                player.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> new BodyShellMenu(id, inv),
                        Component.translatable("gui.ysmbody.body_menu_title")
                ));
            }
        });
    }
}
