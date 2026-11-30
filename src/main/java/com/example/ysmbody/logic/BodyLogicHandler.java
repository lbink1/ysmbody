package com.example.ysmbody.logic;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.BodyContents;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.data.ShopSavedData;
import com.example.ysmbody.entity.BodyDropEntity;
import com.example.ysmbody.network.SyncBodyStatePayload;
import com.example.ysmbody.network.SyncShopStatePayload;
import com.mojang.brigadier.arguments.BoolArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = YsmBodyMod.MODID)
public class BodyLogicHandler {
    private static final ResourceLocation SLIME_SCALE_ID = ResourceLocation.fromNamespaceAndPath(YsmBodyMod.MODID, "slime_scale");

    public static boolean isBindingCurseEnabled(Player player) {
        return player.level().getGameRules().getBoolean(YsmBodyMod.RULE_YSM_BINDING);
    }

    /**
     * Equip a BodyShellItem when right-clicked from hand.
     * Fixes Bug 2: Properly swaps old body into the exact hand slot (or inventory/drop) without losing it!
     */
    public static ItemStack equipFromHand(ServerPlayer player, InteractionHand hand, ItemStack handStack) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        ItemStack oldBody = ItemStack.EMPTY;
        if (att.hasBody()) {
            oldBody = extractBodyWithContents(player);
        }

        ItemStack bodyCopy = handStack.copyWithCount(1);
        BodyContents contents = bodyCopy.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) {
            contents = BodyContents.createFresh("default", "-", "默认模型", player.getGameProfile().getName());
            bodyCopy.set(YsmBodyMod.BODY_CONTENTS.get(), contents);
        }

        loadBodySlotsIntoPlayer(player, contents);
        att.setEquippedBody(bodyCopy);
        applyBodyVisuals(player, contents);
        syncPlayerState(player);
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_DIAMOND.value(), SoundSource.PLAYERS, 1.0F, 1.1F);

        // Return oldBody directly to the hand that held the single BodyShellItem so nothing is ever lost!
        if (!oldBody.isEmpty()) {
            return oldBody;
        }
        return ItemStack.EMPTY;
    }

    /**
     * Equip a BodyShellItem from the BodyShellMenu slot (supports swapping!).
     */
    public static void equipFromMenu(ServerPlayer player, ItemStack newBodyStack) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) {
            // Save current player slots into the old body and drop/return to hotbar
            ItemStack oldBody = extractBodyWithContents(player);
            if (!oldBody.isEmpty()) {
                placeIntoHotbarOrDrop(player, oldBody);
            }
        }

        ItemStack bodyCopy = newBodyStack.copyWithCount(1);
        BodyContents contents = bodyCopy.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) {
            contents = BodyContents.createFresh("default", "-", "默认模型", player.getGameProfile().getName());
            bodyCopy.set(YsmBodyMod.BODY_CONTENTS.get(), contents);
        }

        loadBodySlotsIntoPlayer(player, contents);
        att.setEquippedBody(bodyCopy);
        applyBodyVisuals(player, contents);
        syncPlayerState(player);
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_DIAMOND.value(), SoundSource.PLAYERS, 1.0F, 1.1F);
    }

    private static void loadBodySlotsIntoPlayer(ServerPlayer player, BodyContents contents) {
        Inventory inv = player.getInventory();
        List<ItemStack> stored = contents.storedSlots();
        for (int i = 0; i < 27; i++) {
            inv.setItem(9 + i, i < stored.size() ? stored.get(i).copy() : ItemStack.EMPTY);
        }
        for (int i = 0; i < 4; i++) {
            int idx = 27 + i;
            inv.armor.set(i, idx < stored.size() ? stored.get(idx).copy() : ItemStack.EMPTY);
        }
        inv.offhand.set(0, 31 < stored.size() ? stored.get(31).copy() : ItemStack.EMPTY);
    }

    public static ItemStack extractBodyWithContents(ServerPlayer player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        ItemStack bodyStack = att.getEquippedBody().copy();
        if (bodyStack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        BodyContents contents = bodyStack.get(YsmBodyMod.BODY_CONTENTS.get());
        if (contents == null) {
            contents = BodyContents.createFresh("default", "-", "默认模型", player.getGameProfile().getName());
        }

        Inventory inv = player.getInventory();
        List<ItemStack> savedSlots = new ArrayList<>(BodyContents.STORED_SIZE);
        for (int i = 0; i < 27; i++) {
            savedSlots.add(inv.getItem(9 + i).copy());
            inv.setItem(9 + i, ItemStack.EMPTY);
        }
        for (int i = 0; i < 4; i++) {
            savedSlots.add(inv.armor.get(i).copy());
            inv.armor.set(i, ItemStack.EMPTY);
        }
        savedSlots.add(inv.offhand.get(0).copy());
        inv.offhand.set(0, ItemStack.EMPTY);

        bodyStack.set(YsmBodyMod.BODY_CONTENTS.get(), contents.withStoredSlots(savedSlots));
        att.setEquippedBody(ItemStack.EMPTY);
        applySlimeVisuals(player);
        syncPlayerState(player);
        player.inventoryMenu.broadcastChanges();
        return bodyStack;
    }

    public static void placeIntoHotbarOrDrop(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        Inventory inv = player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i).isEmpty()) {
                inv.setItem(i, stack);
                return;
            }
        }
        player.drop(stack, false);
    }

    public static void applyBodyVisuals(ServerPlayer player, BodyContents contents) {
        AttributeInstance scaleAttr = player.getAttribute(Attributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.removeModifier(SLIME_SCALE_ID);
        }
        player.refreshDisplayName();
        YsmBridge.applyModelToPlayer(player, contents.modelId(), contents.textureId());
    }

    public static void applySlimeVisuals(ServerPlayer player) {
        AttributeInstance scaleAttr = player.getAttribute(Attributes.SCALE);
        if (scaleAttr != null && !scaleAttr.hasModifier(SLIME_SCALE_ID)) {
            scaleAttr.addTransientModifier(new AttributeModifier(SLIME_SCALE_ID, -0.62, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        player.refreshDisplayName();
    }

    public static void syncPlayerState(ServerPlayer player) {
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player,
                new SyncBodyStatePayload(player.getId(), att.getEquippedBody(), isBindingCurseEnabled(player))
        );
    }

    public static void syncShopState(ServerPlayer player) {
        ShopSavedData shop = ShopSavedData.get(player.serverLevel());
        PacketDistributor.sendToPlayer(player, new SyncShopStatePayload(
                shop.getPriceForPlayer(player.getUUID()),
                !shop.hasClaimedFree(player.getUUID()),
                shop.getPurchasedOwners()
        ));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);

        // Record last safe ground position for void recovery
        if (player.onGround() && player.getY() > player.level().getMinBuildHeight() + 2) {
            BlockPos below = player.blockPosition().below();
            if (!player.level().getBlockState(below).isAir()) {
                att.updateSafePos(player.blockPosition(), player.level().dimension().location().toString());
            }
        }

        // Every 20 ticks, ensure YSM model matches the player's equipped BodyShellItem (prevents free switching in YSM GUI)
        if (att.hasBody() && player.tickCount % 20 == 0) {
            BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null) {
                String currentYsmId = YsmBridge.getCurrentYsmModelId(player);
                if (!currentYsmId.isEmpty() && !currentYsmId.equals(contents.modelId())) {
                    YsmBridge.applyModelToPlayer(player, contents.modelId(), contents.textureId());
                }
            }
        }

        // Enforce Slime Form slot restriction: slots 9..40 are completely disabled when no body is worn!
        if (!att.hasBody()) {
            applySlimeVisuals(player);
            Inventory inv = player.getInventory();
            boolean ejectedAny = false;
            for (int i = 9; i < 36; i++) {
                ItemStack s = inv.getItem(i);
                if (!s.isEmpty()) {
                    inv.setItem(i, ItemStack.EMPTY);
                    player.drop(s, false);
                    ejectedAny = true;
                }
            }
            for (int i = 0; i < 4; i++) {
                ItemStack s = inv.armor.get(i);
                if (!s.isEmpty()) {
                    inv.armor.set(i, ItemStack.EMPTY);
                    player.drop(s, false);
                    ejectedAny = true;
                }
            }
            ItemStack off = inv.offhand.get(0);
            if (!off.isEmpty()) {
                inv.offhand.set(0, ItemStack.EMPTY);
                player.drop(off, false);
                ejectedAny = true;
            }
            if (ejectedAny) {
                player.displayClientMessage(Component.translatable("message.ysmbody.slime_no_bag").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
            if (att.hasBody()) {
                BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) applyBodyVisuals(player, contents);
            } else {
                applySlimeVisuals(player);
            }
            syncPlayerState(player);
            syncShopState(player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            PlayerBodyAttachment att = target.getData(YsmBodyMod.PLAYER_BODY);
            PacketDistributor.sendToPlayer(
                    viewer,
                    new SyncBodyStatePayload(target.getId(), att.getEquippedBody(), isBindingCurseEnabled(target))
            );
        }
    }

    @SubscribeEvent
    public static void onNameFormat(PlayerEvent.NameFormat event) {
        Player player = event.getEntity();
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (att.hasBody()) {
            BodyContents contents = att.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null) {
                event.setDisplayname(Component.literal(contents.getEffectiveOverheadName()));
            }
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        if (left.is(YsmBodyMod.BODY_SHELL.get()) && event.getRight().isEmpty()) {
            String newName = event.getName();
            BodyContents contents = left.get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null && newName != null && !newName.isBlank()) {
                ItemStack out = left.copy();
                BodyContents updated = contents.withCustomName(newName);
                out.set(YsmBodyMod.BODY_CONTENTS.get(), updated);
                out.set(DataComponents.CUSTOM_NAME, Component.literal(newName).withStyle(ChatFormatting.AQUA));
                event.setOutput(out);
                event.setCost(1);
                event.setMaterialCost(0);
            }
        }
    }

    @SubscribeEvent
    public static void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof ArmorStand stand)) return;
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();

        if (held.is(YsmBodyMod.BODY_SHELL.get())) {
            if (!player.level().isClientSide) {
                ItemStack existing = stand.getPersistentData().contains("YsmBodyItem")
                        ? ItemStack.parseOptional(player.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"))
                        : ItemStack.EMPTY;

                stand.getPersistentData().put("YsmBodyItem", held.copyWithCount(1).save(player.registryAccess()));
                BodyContents contents = held.get(YsmBodyMod.BODY_CONTENTS.get());
                if (contents != null) {
                    stand.setCustomName(Component.literal(contents.getEffectiveOverheadName()));
                    stand.setCustomNameVisible(true);
                    stand.setShowArms(true);
                }
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                if (!existing.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(existing);
                }
                player.level().playSound(null, stand.blockPosition(), SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            event.setCanceled(true);
        } else if (held.isEmpty() && player.isShiftKeyDown() && stand.getPersistentData().contains("YsmBodyItem")) {
            if (!player.level().isClientSide) {
                ItemStack body = ItemStack.parseOptional(player.registryAccess(), stand.getPersistentData().getCompound("YsmBodyItem"));
                stand.getPersistentData().remove("YsmBodyItem");
                stand.setCustomName(null);
                stand.setCustomNameVisible(false);
                if (!body.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(body);
                }
                player.level().playSound(null, stand.blockPosition(), SoundEvents.ARMOR_STAND_HIT, SoundSource.BLOCKS, 1.0F, 1.2F);
            }
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        if (!att.hasBody()) return;

        if (isBindingCurseEnabled(player)) {
            return;
        }

        ItemStack bodyDropStack = extractBodyWithContents(player);
        if (bodyDropStack.isEmpty()) return;

        ServerLevel level = player.serverLevel();
        Vec3 spawnPos = player.position();
        boolean inVoid = event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || player.getY() < level.getMinBuildHeight();

        if (inVoid) {
            BlockPos safe = att.getLastSafePos();
            if (safe.equals(BlockPos.ZERO)) {
                safe = level.getSharedSpawnPos();
            }
            spawnPos = Vec3.atBottomCenterOf(safe.above());
            player.sendSystemMessage(Component.translatable(
                    "message.ysmbody.void_recovered",
                    safe.getX(), safe.getY() + 1, safe.getZ()
            ).withStyle(ChatFormatting.GOLD));
        } else {
            player.sendSystemMessage(Component.translatable(
                    "message.ysmbody.death_dropped",
                    (int) spawnPos.x, (int) spawnPos.y, (int) spawnPos.z
            ).withStyle(ChatFormatting.YELLOW));
        }

        BodyDropEntity dropEntity = new BodyDropEntity(YsmBodyMod.BODY_DROP.get(), level);
        dropEntity.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, player.getYRot(), 0.0F);
        dropEntity.setBodyStack(bodyDropStack);
        dropEntity.setOwnerUUID(player.getUUID());
        level.addFreshEntity(dropEntity);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer newPlayer)) return;
        if (!(event.getOriginal() instanceof ServerPlayer oldPlayer)) return;

        PlayerBodyAttachment oldAtt = oldPlayer.getData(YsmBodyMod.PLAYER_BODY);
        PlayerBodyAttachment newAtt = newPlayer.getData(YsmBodyMod.PLAYER_BODY);
        newAtt.updateSafePos(oldAtt.getLastSafePos(), oldAtt.getLastSafeDim());

        if (event.isWasDeath() && isBindingCurseEnabled(newPlayer) && oldAtt.hasBody()) {
            newAtt.setEquippedBody(oldAtt.getEquippedBody().copy());
            BodyContents contents = newAtt.getEquippedBody().get(YsmBodyMod.BODY_CONTENTS.get());
            if (contents != null) {
                loadBodySlotsIntoPlayer(newPlayer, contents);
                applyBodyVisuals(newPlayer, contents);
            }
        } else {
            newAtt.setEquippedBody(ItemStack.EMPTY);
            applySlimeVisuals(newPlayer);
        }
        syncPlayerState(newPlayer);
        syncShopState(newPlayer);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("gamerule")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("ysmbodyrule")
                                .then(Commands.literal("bangding")
                                        .then(Commands.argument("value", BoolArgumentType.bool())
                                                .executes(ctx -> {
                                                    boolean val = BoolArgumentType.getBool(ctx, "value");
                                                    GameRules.BooleanValue rule = ctx.getSource().getServer().getGameRules().getRule(YsmBodyMod.RULE_YSM_BINDING);
                                                    rule.set(val, ctx.getSource().getServer());
                                                    for (ServerPlayer sp : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                                                        syncPlayerState(sp);
                                                    }
                                                    ctx.getSource().sendSuccess(() -> Component.translatable("message.ysmbody.binding_rule_set", val), true);
                                                    return 1;
                                                }))))
        );
    }
}
