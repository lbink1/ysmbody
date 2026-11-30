package com.example.ysmbody.client;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.network.OpenShopPayload;
import com.example.ysmbody.network.SyncBodyStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class ClientPacketHandler {
    public static boolean clientBindingCurse = false;

    public static void handleSyncBodyState(SyncBodyStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            clientBindingCurse = payload.bindingCurse();
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity entity = mc.level.getEntity(payload.entityId());
                if (entity instanceof Player player) {
                    PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
                    att.setEquippedBody(payload.bodyStack());
                    player.refreshDisplayName();
                }
            }
        });
    }

    public static void handleOpenShop(OpenShopPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft.getInstance().setScreen(new YsmShopScreen(payload.currentPrice(), payload.purchasedOwners()));
        });
    }
}
