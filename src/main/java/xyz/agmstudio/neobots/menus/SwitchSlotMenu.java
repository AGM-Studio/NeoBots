package xyz.agmstudio.neobots.menus;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.containers.slots.PreviewSlot;
import xyz.agmstudio.neobots.index.CNBMenus;
import xyz.agmstudio.neobots.menus.abstracts.AbstractMenu;
import xyz.agmstudio.neobots.modules.abstracts.item.ModuleItem;
import xyz.agmstudio.neobots.modules.andesite.AndesiteSwitchSlotModule;
import xyz.agmstudio.neobots.modules.brass.BrassSwitchSlotModule;

public class SwitchSlotMenu extends AbstractMenu {
    protected final AndesiteSwitchSlotModule.Data data;
    protected final ItemStack module;

    public static @NotNull SwitchSlotMenu create(int id, Inventory inv) {
        return new SwitchSlotMenu(CNBMenus.SWITCH_SLOT_MODULE.get(), id, inv);
    }

    public SwitchSlotMenu(MenuType<?> menu, int id, Inventory inv) {
        super(menu, id, inv);
        this.module = inv.player.getMainHandItem();
        if (module.getItem() instanceof ModuleItem<?, ?> m && m.getData(inv.player.level(), module.copy()) instanceof AndesiteSwitchSlotModule.Data d) {
            this.data = d;
        } else {
            throw new IllegalArgumentException("Invalid module type for SwitchSlotMenu");
        }
        addPlayerInventory(8, 121, this.data.getStack());
        addSlot(new PreviewSlot(data.getStack(), 18, 80));
    }

    @Override public void handlePacket(int id, boolean value) {
        if (id == 0 && data instanceof BrassSwitchSlotModule.Data brass) {
            brass.setSkipEmpty(value);
            data.save();
        } else if (id == 1) {
            data.save(inventory.player.getMainHandItem());
        }
    }

    @Override public void handlePacket(int id, int value) {
        if (id == 0) {
            data.setValue(value);
            data.save();
        } else if (id == 1 && data instanceof BrassSwitchSlotModule.Data brass) {
            brass.setMode(value);
            data.save();
        }
    }

    @Override public boolean stillValid(@NotNull Player player) { return player.getMainHandItem() == module; }
    @Override public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) { return ItemStack.EMPTY; }
}