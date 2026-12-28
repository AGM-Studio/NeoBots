package xyz.agmstudio.neobots.menus;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.containers.slotgroups.SlotGroupHolder;
import xyz.agmstudio.neobots.containers.slots.FilterSlot;
import xyz.agmstudio.neobots.containers.slots.PreviewSlot;
import xyz.agmstudio.neobots.index.CNBMenus;
import xyz.agmstudio.neobots.menus.abstracts.AbstractMenu;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleItem;
import xyz.agmstudio.neobots.modules.brass.BrassBreakModule;

public class BreakModuleMenu extends AbstractMenu {
    protected final BrassBreakModule.Data data;
    protected final ItemStack module;
    protected final FilterSlot filterSlot;
    protected final SlotGroupHolder filterHolder;

    public static @NotNull BreakModuleMenu create(int id, Inventory inv) {
        return new BreakModuleMenu(CNBMenus.BREAK_MODULE.get(), id, inv);
    }

    public BreakModuleMenu(MenuType<?> menu, int id, Inventory inv) {
        super(menu, id, inv);
        this.module = inv.player.getMainHandItem();
        if (module.getItem() instanceof ModuleItem<?, ?> m && m.getData(inv.player.level(), module.copy()) instanceof BrassBreakModule.Data d) {
            this.data = d;
        } else throw new IllegalArgumentException("Invalid module type for BreakModuleMenu");

        this.filterSlot = new FilterSlot(data.getFilter(), 26, 48, f -> { data.setFilter(f); data.save(); });
        this.filterHolder = SlotGroupHolder.of(this, filterSlot);

        addPlayerInventory(8, 121, this.data.getStack());
        addSlot(new PreviewSlot(data.getStack(), 18, 80));
    }

    @Override public void handlePacket(int id, boolean value) {
        if (id == 0) {
            data.setSkip(value);
            data.save();
        } else if (id == 1) {
            data.save(inventory.player.getMainHandItem());
        } else if (id == 2) {
            data.setDynamic(value);
            data.save();
        } else if (id == 3) {
            data.setPickup(value);
            data.save();
        }
    }

    @Override public boolean stillValid(@NotNull Player player) { return player.getMainHandItem() == module; }

    @Override public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        if (stack == data.getStack()) return ItemStack.EMPTY;

        SlotGroupHolder source = findGroup(index);
        if (source == filterHolder && filterSlot.hasItem()) filterSlot.set(ItemStack.EMPTY);
        else if (source == playerInventoryGroup && !filterSlot.hasItem()) filterSlot.set(stack.copy());
        return ItemStack.EMPTY;
    }
}