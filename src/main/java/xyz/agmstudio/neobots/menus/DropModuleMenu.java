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
import xyz.agmstudio.neobots.modules.brass.BrassDropModule;

public class DropModuleMenu extends AbstractMenu {
    protected final BrassDropModule.Data data;
    protected final ItemStack module;
    protected final FilterSlot filterSlot;
    protected final SlotGroupHolder filterHolder;

    public static @NotNull DropModuleMenu create(int id, Inventory inv) {
        return new DropModuleMenu(CNBMenus.DROP_MODULE.get(), id, inv);
    }

    public DropModuleMenu(MenuType<?> menu, int id, Inventory inv) {
        super(menu, id, inv);
        this.module = inv.player.getMainHandItem();
        if (module.getItem() instanceof ModuleItem<?, ?> m && m.getData(inv.player.level(), module.copy()) instanceof BrassDropModule.Data d) {
            this.data = d;
        } else throw new IllegalArgumentException("Invalid module type for DropModuleMenu");

        this.filterSlot = new FilterSlot(data.getFilter(), 20, 51, f -> {
            data.setFilter(f);
            data.save();
        });
        this.filterHolder = SlotGroupHolder.of(this, filterSlot);

        addPlayerInventory(8, 123, this.data.getStack());
        addSlot(new PreviewSlot(data.getStack(), 18, 82));
    }

    @Override public void handlePacket(int id, boolean value) {
        if (id == -1) data.save(inventory.player.getMainHandItem());
        else if (id == 0) { data.setSkip(value); data.save(); }
        else if (id == 1) { data.setDynamic(value); data.save(); }
        else if (id == 2) { data.setHandOnly(value); data.save(); }
    }

    @Override public void handlePacket(int id, int value) {
        if (value < 1 || value > 576) return;
        data.setCount(value);
        data.save();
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