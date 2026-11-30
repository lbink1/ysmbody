package com.example.ysmbody.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record BodyContents(
        String modelId,
        String textureId,
        String modelDisplayName,
        String buyerName,
        String customName,
        List<ItemStack> storedSlots // 32 slots: 0..26 = main inv (9..35), 27..30 = armor (36..39), 31 = offhand (40)
) {
    public static final int STORED_SIZE = 32;

    public static final Codec<BodyContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("model_id").forGetter(BodyContents::modelId),
            Codec.STRING.optionalFieldOf("texture_id", "-").forGetter(BodyContents::textureId),
            Codec.STRING.fieldOf("model_display_name").forGetter(BodyContents::modelDisplayName),
            Codec.STRING.fieldOf("buyer_name").forGetter(BodyContents::buyerName),
            Codec.STRING.fieldOf("custom_name").forGetter(BodyContents::customName),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("stored_slots").forGetter(BodyContents::storedSlots)
    ).apply(instance, BodyContents::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STACK_LIST_CODEC =
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list());

    public static final StreamCodec<RegistryFriendlyByteBuf, BodyContents> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, data.modelId());
                ByteBufCodecs.STRING_UTF8.encode(buf, data.textureId());
                ByteBufCodecs.STRING_UTF8.encode(buf, data.modelDisplayName());
                ByteBufCodecs.STRING_UTF8.encode(buf, data.buyerName());
                ByteBufCodecs.STRING_UTF8.encode(buf, data.customName());
                STACK_LIST_CODEC.encode(buf, data.storedSlots());
            },
            buf -> new BodyContents(
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    STACK_LIST_CODEC.decode(buf)
            )
    );

    public static BodyContents createFresh(String modelId, String textureId, String modelDisplayName, String buyerName) {
        List<ItemStack> empty = new ArrayList<>(STORED_SIZE);
        for (int i = 0; i < STORED_SIZE; i++) {
            empty.add(ItemStack.EMPTY);
        }
        String tex = (textureId == null || textureId.isBlank()) ? "-" : textureId;
        return new BodyContents(modelId, tex, modelDisplayName, buyerName, "", empty);
    }

    public String getEffectiveOverheadName() {
        if (customName != null && !customName.isBlank()) {
            return customName;
        }
        return buyerName;
    }

    public BodyContents withCustomName(String newCustomName) {
        return new BodyContents(modelId, textureId, modelDisplayName, buyerName, newCustomName == null ? "" : newCustomName, storedSlots);
    }

    public BodyContents withStoredSlots(List<ItemStack> newSlots) {
        return new BodyContents(modelId, textureId, modelDisplayName, buyerName, customName, newSlots);
    }
}
