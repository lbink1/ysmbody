package com.example.ysmbody.menu;

import com.example.ysmbody.YsmBodyMod;
import com.example.ysmbody.data.PlayerBodyAttachment;
import com.example.ysmbody.logic.BodyLogicHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class BodyShellMenu extends AbstractContainerMenu {
    private final SimpleContainer bodyContainer = new SimpleContainer(1);
    private final Player player;
    private boolean updatingSlot = false;

    public BodyShellMenu(int containerId, Inventory playerInv) {
        super(YsmBodyMod.BODY_MENU.get(), containerId);
        this.player = playerInv.player;

        PlayerBodyAttachment att = player.getData(YsmBodyMod.PLAYER_BODY);
        this.bodyContainer.setItem(0, att.getEquippedBody().copy());

        this.addSlot(new Slot(bodyContainer, 0, 80, 32) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                if (BodyLogicHandler.isBindingCurseEnabled(player)) return false;
                return stack.is(YsmBodyMod.BODY_SHELL.get());
            }

            @Override
            public boolean mayPickup(Player p) {
                return !BodyLogicHandler.isBindingCurseEnabled(p);
            }

            @Override
            public void setChanged() {
                super.setChanged();
                if (updatingSlot) return;
                if (player instanceof ServerPlayer serverPlayer) {
                    updatingSlot = true;
                    try {
                        ItemStack currentInSlot = getItem();
                        PlayerBodyAttachment attachment = serverPlayer.getData(YsmBodyMod.PLAYER_BODY);
                        if (currentInSlot.isEmpty() && attachment.hasBody()) {
                            BodyLogicHandler.extractBodyWithContents(serverPlayer);
                        } else if (!currentInSlot.isEmpty()) {
                            BodyLogicHandler.equipFromMenu(serverPlayer, currentInSlot);
                            // Keep slot synchronized with equippedBody
                            bodyContainer.setItem(0, serverPlayer.getData(YsmBodyMod.PLAYER_BODY).getEquippedBody().copy());
                        }
                    } finally {
                        updatingSlot = false;
                    }
                }
            }
        });

        // Player Hotbar ONLY (slots 0..8) at y = 84
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInv, col, 8 + col * 18, 84));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index == 0) {
            if (!this.moveItemStackTo(stack, 1, 10, true)) return ItemStack.EMPTY;
        } else {
            if (stack.is(YsmBodyMod.BODY_SHELL.get())) {
                if (!this.moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
            } else {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
