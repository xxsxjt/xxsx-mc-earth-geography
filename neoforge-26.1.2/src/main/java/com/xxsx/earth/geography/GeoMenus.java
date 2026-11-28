package com.xxsx.earth.geography;

import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Container menu for the Geological Survey Table (sample + paper -> regional report / climate atlas).
 */
public final class GeoMenus {
    private GeoMenus() {
    }

    @IPNPlayerSideOnly
    public static final class SurveyTableMenu extends AbstractContainerMenu {
        private final Container container;
        private final BlockPos pos;

        public static SurveyTableMenu createClient(int id, Inventory inv, FriendlyByteBuf buf) {
            return new SurveyTableMenu(id, inv, new SimpleContainer(3), buf.readBlockPos());
        }

        public SurveyTableMenu(int id, Inventory inv, Container container, BlockPos pos) {
            super(EarthGeography.SURVEY_TABLE_MENU.get(), id);
            checkContainerSize(container, 3);
            this.container = container;
            this.pos = pos;
            container.startOpen(inv.player);

            // Slot 0: Core Sample, Soil Sample, or Seismic Profile Strip
            addSlot(new Slot(container, 0, 34, 34) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(EarthGeography.CORE_SAMPLE.get())
                            || stack.is(EarthGeography.SOIL_SAMPLE.get())
                            || stack.is(EarthGeography.SEISMIC_PROFILE_STRIP.get());
                }
            });
            // Slot 1: Paper or Field Barograph Paper
            addSlot(new Slot(container, 1, 70, 34) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(Items.PAPER) || stack.is(EarthGeography.FIELD_BAROGRAPH_PAPER.get());
                }
            });
            // Slot 2: Output Geological Report / Climate Atlas
            addSlot(new Slot(container, 2, 128, 34) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });

            // Player inventory
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
                }
            }
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col, 8 + col * 18, 142));
            }
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            Slot slot = slots.get(index);
            if (!slot.hasItem()) {
                return ItemStack.EMPTY;
            }
            ItemStack raw = slot.getItem();
            ItemStack copy = raw.copy();
            if (index < 3) {
                if (!moveItemStackTo(raw, 3, slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!moveItemStackTo(raw, 0, 2, false)) {
                    return ItemStack.EMPTY;
                }
            }
            if (raw.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            return copy;
        }

        @Override
        public boolean stillValid(Player player) {
            return container.stillValid(player);
        }

        public BlockPos pos() {
            return pos;
        }
    }
}
