package com.example.ysmbody.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

public class ShopSavedData extends SavedData {
    private static final String DATA_NAME = "ysmbody_global_shop";
    public static final int BASE_PRICE = 16;
    public static final int PRICE_INCREMENT = 16;

    private final Map<String, String> purchasedOwners = new HashMap<>();

    public ShopSavedData() {
    }

    public static ShopSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(ShopSavedData::new, ShopSavedData::load, null),
                DATA_NAME
        );
    }

    public static ShopSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        ShopSavedData data = new ShopSavedData();
        CompoundTag mapTag = tag.getCompound("PurchasedOwners");
        for (String key : mapTag.getAllKeys()) {
            data.purchasedOwners.put(key, mapTag.getString(key));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag mapTag = new CompoundTag();
        for (Map.Entry<String, String> entry : purchasedOwners.entrySet()) {
            mapTag.putString(entry.getKey(), entry.getValue());
        }
        tag.put("PurchasedOwners", mapTag);
        return tag;
    }

    public boolean isPurchased(String modelId) {
        return purchasedOwners.containsKey(modelId);
    }

    public String getOwner(String modelId) {
        return purchasedOwners.getOrDefault(modelId, "");
    }

    public int getCurrentPrice() {
        return BASE_PRICE + purchasedOwners.size() * PRICE_INCREMENT;
    }

    public boolean tryPurchase(String modelId, String playerName) {
        if (purchasedOwners.containsKey(modelId)) {
            return false;
        }
        purchasedOwners.put(modelId, playerName);
        setDirty();
        return true;
    }

    public Map<String, String> getPurchasedOwners() {
        return Map.copyOf(purchasedOwners);
    }
}
