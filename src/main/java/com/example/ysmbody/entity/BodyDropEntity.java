package com.example.ysmbody.entity;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;

public class BodyDropEntity extends Entity {
    private static final EntityDataAccessor<ItemStack> DATA_BODY_STACK =
            SynchedEntityData.defineId(BodyDropEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER_UUID =
            SynchedEntityData.defineId(BodyDropEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    public BodyDropEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.setInvulnerable(true);
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_BODY_STACK, ItemStack.EMPTY);
        builder.define(DATA_OWNER_UUID, Optional.empty());
    }

    public void setBodyStack(ItemStack stack) {
        this.entityData.set(DATA_BODY_STACK, stack.copy());
        BodyContents contents = stack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents != null) {
            this.setCustomName(Component.literal("§b[灵魂躯壳] §f" + contents.getEffectiveOverheadName()));
            this.setCustomNameVisible(true);
        }
    }

    public ItemStack getBodyStack() {
        return this.entityData.get(DATA_BODY_STACK);
    }

    public void setOwnerUUID(UUID uuid) {
        this.entityData.set(DATA_OWNER_UUID, Optional.ofNullable(uuid));
    }

    public UUID getOwnerUUID() {
        return this.entityData.get(DATA_OWNER_UUID).orElse(null);
    }

    @Override
    public void tick() {
        super.tick();
        // Gently hover and never despawn
        this.setDeltaMovement(0, Math.sin(this.tickCount * 0.08) * 0.005, 0);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!this.level().isClientSide && hand == InteractionHand.MAIN_HAND) {
            ItemStack stack = getBodyStack();
            if (!stack.isEmpty()) {
                player.getInventory().placeItemBackInInventory(stack.copy());
                this.playSound(SoundEvents.ITEM_PICKUP, 1.0F, 1.0F);
                this.discard();
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false; // Completely immune to damage/lava/void/cactus
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("BodyStack")) {
            setBodyStack(ItemStack.parseOptional(this.registryAccess(), tag.getCompound("BodyStack")));
        }
        if (tag.hasUUID("OwnerUUID")) {
            setOwnerUUID(tag.getUUID("OwnerUUID"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ItemStack stack = getBodyStack();
        if (!stack.isEmpty()) {
            tag.put("BodyStack", stack.save(this.registryAccess()));
        }
        UUID owner = getOwnerUUID();
        if (owner != null) {
            tag.putUUID("OwnerUUID", owner);
        }
    }
}
