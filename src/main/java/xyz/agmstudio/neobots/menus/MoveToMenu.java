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
import xyz.agmstudio.neobots.modules.brass.BrassMoveToModule;

public class MoveToMenu extends AbstractMenu {
    public final BrassMoveToModule.Data data;
    protected final ItemStack module;

    public static @NotNull MoveToMenu create(int id, Inventory inv) {
        return new MoveToMenu(CNBMenus.MOVE_TO_MODULE.get(), id, inv);
    }

    public MoveToMenu(MenuType<?> menu, int id, Inventory inv) {
        super(menu, id, inv);
        this.module = inv.player.getMainHandItem();
        if (module.getItem() instanceof ModuleItem<?, ?> m && m.getData(inv.player.level(), module.copy()) instanceof BrassMoveToModule.Data d) {
            this.data = d;
        } else throw new IllegalArgumentException("Invalid module type for MoveToMenu");

        addPlayerInventory(8, 103, this.data.getStack());
        addSlot(new PreviewSlot(data.getStack(), 18, 62));
    }

    @Override public void handlePacket(int id, boolean value) {
        if (id == -1) data.save(inventory.player.getMainHandItem());
        else if (id == 0) { data.setDynamic(value); data.save(); }
    }

    @Override public void handlePacket(int id, int value) {
        data.setDistance(value);
        data.save();
    }

    @Override public boolean stillValid(@NotNull Player player) { return player.getMainHandItem() == module; }
    @Override public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) { return ItemStack.EMPTY; }
}