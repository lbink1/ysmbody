package com.example.ysmbody.client;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.network.SyncBodyStatePayload;
import com.example.ysmbody.network.SyncShopStatePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

public class ClientPacketHandler {
    public static boolean clientBindingCurse = false;
    public static int clientCurrentPrice = 16;
    public static boolean clientHasFreeQuota = true;
    public static Map<String, String> clientPurchasedOwners = new HashMap<>();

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

    public static void handleSyncShopState(SyncShopStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            clientCurrentPrice = payload.currentPrice();
            clientHasFreeQuota = payload.hasFreeQuota();
            clientPurchasedOwners = new HashMap<>(payload.purchasedOwners());
        });
    }
}
